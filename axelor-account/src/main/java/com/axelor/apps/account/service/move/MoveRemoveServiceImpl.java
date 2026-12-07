/*
 * Axelor Business Solutions
 *
 * Copyright (C) 2005-2026 Axelor (<http://axelor.com>).
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.axelor.apps.account.service.move;

import com.axelor.apps.account.db.Move;
import com.axelor.apps.account.db.MoveLine;
import com.axelor.apps.account.db.Reconcile;
import com.axelor.apps.account.db.repo.MoveLineRepository;
import com.axelor.apps.account.db.repo.MoveRepository;
import com.axelor.apps.account.db.repo.ReconcileRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.account.service.AccountCustomerService;
import com.axelor.apps.account.service.accountingsituation.AccountingSituationService;
import com.axelor.apps.account.service.reconcile.UnreconcileService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.db.JPA;
import com.axelor.i18n.I18n;
import com.axelor.utils.service.ArchivingService;
import com.google.common.collect.Lists;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;

public class MoveRemoveServiceImpl implements MoveRemoveService {

  protected MoveRepository moveRepo;

  protected MoveLineRepository moveLineRepo;

  protected ArchivingService archivingService;

  protected UnreconcileService unReconcileService;

  protected AccountingSituationService accountingSituationService;

  protected AccountCustomerService accountCustomerService;

  @Inject
  public MoveRemoveServiceImpl(
      MoveRepository moveRepo,
      MoveLineRepository moveLineRepo,
      ArchivingService archivingService,
      UnreconcileService unReconcileService,
      AccountingSituationService accountingSituationService,
      AccountCustomerService accountCustomerService) {
    this.moveRepo = moveRepo;
    this.moveLineRepo = moveLineRepo;
    this.archivingService = archivingService;
    this.unReconcileService = unReconcileService;
    this.accountingSituationService = accountingSituationService;
    this.accountCustomerService = accountCustomerService;
  }

  @Override
  public void archiveDaybookMove(Move move) throws Exception {
    if (move.getStatusSelect().equals(MoveRepository.STATUS_DAYBOOK)) {
      this.checkMoveBeforeRemove(move);
      this.cleanMoveToArchived(move);
      move = this.updateMoveToArchived(move);
      this.archiveMove(move);
      this.updateSystem(move);
    }
  }

  @Transactional(rollbackOn = {Exception.class})
  protected Move updateMoveToArchived(Move move) throws AxelorException {

    if (move.getStatusSelect().equals(MoveRepository.STATUS_ACCOUNTED)) {
      throw new AxelorException(
          move,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(AccountExceptionMessage.MOVE_CANCEL_4));
    }

    move.setStatusSelect(MoveRepository.STATUS_CANCELED);
    return move;
  }

  protected void cleanMoveToArchived(Move move) throws Exception {
    for (MoveLine moveLine : move.getMoveLineList()) {
      for (Reconcile reconcile : moveLine.getDebitReconcileList()) {
        if (reconcile.getStatusSelect() != ReconcileRepository.STATUS_CANCELED) {
          unReconcileService.unreconcile(reconcile);
        }
      }
      for (Reconcile reconcile : moveLine.getCreditReconcileList()) {
        if (reconcile.getStatusSelect() != ReconcileRepository.STATUS_CANCELED) {
          unReconcileService.unreconcile(reconcile);
        }
      }
    }
  }

  protected void updateSystem(Move move) throws Exception {
    for (MoveLine moveLine : move.getMoveLineList()) {
      if (moveLine.getPartner() != null) {
        accountCustomerService.updateAccountingSituationCustomerAccount(
            accountingSituationService.getAccountingSituation(
                moveLine.getPartner(), move.getCompany()),
            true,
            true,
            true);
        accountingSituationService.updateCustomerCredit(moveLine.getPartner());
      }
    }
  }

  @Override
  public void checkMoveBeforeRemove(Move move) throws Exception {
    String errorMessage = "";
    Map<String, String> objectsLinkToMoveMap = archivingService.getObjectLinkTo(move, move.getId());
    String moveModelError = null;
    for (Map.Entry<String, String> entry : objectsLinkToMoveMap.entrySet()) {
      String modelName = I18n.get(archivingService.getModelTitle(entry.getKey()));
      if (!entry.getKey().equals("MoveLine") && !entry.getKey().equals("MoveLineMassEntry")) {
        if (moveModelError == null) {
          moveModelError = modelName;
        } else {
          moveModelError += ", " + modelName;
        }
      }
    }
    if (moveModelError != null && move.getStatusSelect() == MoveRepository.STATUS_DAYBOOK) {
      errorMessage +=
          String.format(
              I18n.get(AccountExceptionMessage.MOVE_ARCHIVE_NOT_OK_BECAUSE_OF_LINK_WITH),
              move.getReference(),
              moveModelError);
    } else if (moveModelError != null
        && (move.getStatusSelect() == MoveRepository.STATUS_NEW
            || move.getStatusSelect() == MoveRepository.STATUS_SIMULATED)) {
      errorMessage +=
          String.format(
              I18n.get(AccountExceptionMessage.MOVE_REMOVE_NOT_OK_BECAUSE_OF_LINK_WITH),
              move.getReference(),
              moveModelError);
    }

    for (MoveLine moveLine : move.getMoveLineList()) {

      errorMessage += checkMoveLineBeforeRemove(moveLine);
    }
    if (errorMessage != null && !errorMessage.isEmpty()) {
      throw new AxelorException(TraceBackRepository.CATEGORY_INCONSISTENCY, errorMessage);
    }
  }

  protected String checkMoveLineBeforeRemove(MoveLine moveLine) throws AxelorException {
    String errorMessage = "";
    Map<String, String> objectsLinkToMoveLineMap =
        archivingService.getObjectLinkTo(moveLine, moveLine.getId());
    for (Map.Entry<String, String> entry : objectsLinkToMoveLineMap.entrySet()) {
      String modelName = entry.getKey();
      List<String> modelsToIgnore = getModelsToIgnoreList();
      if (!modelsToIgnore.contains(modelName)
          && moveLine.getMove().getStatusSelect() == MoveRepository.STATUS_DAYBOOK) {
        errorMessage +=
            String.format(
                I18n.get(AccountExceptionMessage.MOVE_LINE_ARCHIVE_NOT_OK_BECAUSE_OF_LINK_WITH),
                moveLine.getName(),
                modelName);
      } else if (!modelsToIgnore.contains(modelName)
          && (moveLine.getMove().getStatusSelect() == MoveRepository.STATUS_NEW
              || moveLine.getMove().getStatusSelect() == MoveRepository.STATUS_SIMULATED)) {
        errorMessage +=
            String.format(
                I18n.get(AccountExceptionMessage.MOVE_LINE_REMOVE_NOT_OK_BECAUSE_OF_LINK_WITH),
                moveLine.getName(),
                modelName);
      }
    }
    return errorMessage;
  }

  @Override
  public List<String> getModelsToIgnoreList() {
    return Lists.newArrayList(
        "Move",
        "Reconcile",
        "InvoiceTerm",
        "AnalyticMoveLine",
        "TaxPaymentMoveLine",
        "MoveLineMassEntry");
  }

  @Override
  @Transactional
  public Move archiveMove(Move move) {
    move.setArchived(true);
    for (MoveLine moveLine : move.getMoveLineList()) {
      moveLine.setArchived(true);
    }
    return move;
  }

  @Override
  public int deleteMultiple(List<? extends Move> moveList) {
    int errorNB = 0;
    if (moveList == null) {
      return errorNB;
    }
    for (Move move : moveList) {
      try {
        move = moveRepo.find(move.getId());
        if (move.getStatusSelect().equals(MoveRepository.STATUS_NEW)
            || move.getStatusSelect().equals(MoveRepository.STATUS_SIMULATED)) {
          this.deleteMove(move);
        } else if (move.getStatusSelect().equals(MoveRepository.STATUS_DAYBOOK)) {
          this.archiveDaybookMove(move);
        } else if (move.getStatusSelect().equals(MoveRepository.STATUS_CANCELED)) {
          this.archiveMove(move);
        }
      } catch (Exception e) {
        TraceBackService.trace(e);
        errorNB += 1;
      } finally {
        JPA.clear();
      }
    }
    return errorNB;
  }

  @Override
  @Transactional
  public void deleteMove(Move move) {
    moveRepo.remove(move);
    JPA.flush();
  }

  @Override
  public void removeSimulatedMoveReconciles(Move move) throws AxelorException {
    if (move.getStatusSelect() != MoveRepository.STATUS_SIMULATED
        || CollectionUtils.isEmpty(move.getMoveLineList())) {
      return;
    }
    Set<Reconcile> reconcileSet = new HashSet<>();
    for (MoveLine moveLine : move.getMoveLineList()) {
      if (CollectionUtils.isNotEmpty(moveLine.getDebitReconcileList())) {
        reconcileSet.addAll(moveLine.getDebitReconcileList());
      }
      if (CollectionUtils.isNotEmpty(moveLine.getCreditReconcileList())) {
        reconcileSet.addAll(moveLine.getCreditReconcileList());
      }
    }
    for (Reconcile reconcile : reconcileSet) {
      if (reconcile.getStatusSelect() != ReconcileRepository.STATUS_CANCELED) {
        unReconcileService.unreconcile(reconcile);
      }
      reconcile.getDebitMoveLine().getDebitReconcileList().remove(reconcile);
      reconcile.getCreditMoveLine().getCreditReconcileList().remove(reconcile);
      JPA.remove(reconcile);
    }
  }
}
