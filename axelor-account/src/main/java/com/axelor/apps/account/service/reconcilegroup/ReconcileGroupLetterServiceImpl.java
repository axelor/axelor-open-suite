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
package com.axelor.apps.account.service.reconcilegroup;

import com.axelor.apps.account.db.MoveLine;
import com.axelor.apps.account.db.ReconcileGroup;
import com.axelor.apps.account.db.repo.MoveLineRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.account.service.moveline.MoveLineService;
import com.axelor.apps.account.service.payment.PaymentService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.i18n.I18n;
import com.axelor.utils.helpers.StringHtmlListBuilder;
import com.google.inject.Inject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;

public class ReconcileGroupLetterServiceImpl implements ReconcileGroupLetterService {

  protected MoveLineRepository moveLineRepository;
  protected MoveLineService moveLineService;
  protected PaymentService paymentService;

  @Inject
  public ReconcileGroupLetterServiceImpl(
      MoveLineRepository moveLineRepository,
      MoveLineService moveLineService,
      PaymentService paymentService) {
    this.moveLineRepository = moveLineRepository;
    this.moveLineService = moveLineService;
    this.paymentService = paymentService;
  }

  @Override
  public void letter(ReconcileGroup reconcileGroup) throws AxelorException {
    moveLineService.reconcileMoveLines(getMoveLinesToLetter(reconcileGroup));
  }

  @Override
  public void letterOrThrow(ReconcileGroup reconcileGroup) throws AxelorException {
    Comparator<MoveLine> byDate = Comparator.comparing(MoveLine::getDate);
    for (Pair<List<MoveLine>, List<MoveLine>> moveLineLists :
        moveLineService
            .getPopulatedReconcilableMoveLineMap(getMoveLinesToLetter(reconcileGroup))
            .values()) {
      List<MoveLine> creditMoveLineList = moveLineLists.getLeft();
      List<MoveLine> debitMoveLineList = moveLineLists.getRight();
      creditMoveLineList.sort(byDate);
      debitMoveLineList.sort(byDate);
      paymentService.useExcessPaymentOnMoveLines(debitMoveLineList, creditMoveLineList);
    }
  }

  protected List<MoveLine> getMoveLinesToLetter(ReconcileGroup reconcileGroup)
      throws AxelorException {
    Company company = reconcileGroup.getCompany();
    if (company == null) {
      return new ArrayList<>();
    }
    checkMoveLines(reconcileGroup, company);
    return moveLineRepository
        .all()
        .filter("self.reconcileGroup = :reconcileGroup AND self.move.company = :company")
        .bind("reconcileGroup", reconcileGroup)
        .bind("company", company)
        .fetch();
  }

  protected void checkMoveLines(ReconcileGroup reconcileGroup, Company company)
      throws AxelorException {
    List<MoveLine> moveLines =
        moveLineRepository
            .all()
            .filter("self.reconcileGroup = :reconcileGroup AND self.move.company != :company")
            .bind("reconcileGroup", reconcileGroup)
            .bind("company", company)
            .fetch();
    if (CollectionUtils.isEmpty(moveLines)) {
      return;
    }
    throw new AxelorException(
        reconcileGroup,
        TraceBackRepository.CATEGORY_INCONSISTENCY,
        I18n.get(AccountExceptionMessage.RECONCILE_GROUP_WRONG_COMPANY_ON_MOVE_LINES),
        reconcileGroup.getCode(),
        reconcileGroup.getCompany().getName(),
        StringHtmlListBuilder.formatMessage(
            moveLines.stream().map(MoveLine::getName).collect(Collectors.toList())));
  }
}
