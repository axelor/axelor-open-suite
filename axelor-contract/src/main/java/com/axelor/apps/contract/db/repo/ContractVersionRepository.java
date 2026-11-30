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
package com.axelor.apps.contract.db.repo;

import com.axelor.apps.contract.db.Contract;
import com.axelor.apps.contract.db.ContractLine;
import com.axelor.apps.contract.db.ContractVersion;
import com.axelor.apps.contract.service.ContractLinePackService;
import com.axelor.apps.contract.service.app.AppContractService;
import com.axelor.inject.Beans;
import com.axelor.utils.helpers.ModelHelper;
import jakarta.inject.Inject;
import java.util.Comparator;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;

public class ContractVersionRepository extends AbstractContractVersionRepository {

  protected ContractLineRepository contractLineRepository;

  @Inject
  public ContractVersionRepository(ContractLineRepository contractLineRepository) {
    this.contractLineRepository = contractLineRepository;
  }

  @Override
  public ContractVersion save(ContractVersion contractVersion) {
    List<ContractLine> contractLineList = contractVersion.getContractLineList();
    if (CollectionUtils.isNotEmpty(contractLineList)) {
      ContractLinePackService contractLinePackService = Beans.get(ContractLinePackService.class);
      if (Beans.get(AppContractService.class).getAppContract().getIsPackManagement()) {
        contractLinePackService.computePackTotal(contractLineList);
      } else {
        contractLinePackService.resetPackTotal(contractLineList);
      }
    }
    return super.save(contractVersion);
  }

  public ContractVersion copy(Contract contract, boolean isNextVersion) {
    ContractVersion newVersion = new ContractVersion();
    ContractVersion currentVersion = contract.getCurrentContractVersion();

    newVersion.setStatusSelect(ContractVersionRepository.DRAFT_VERSION);
    if (isNextVersion) {
      newVersion.setNextContract(contract);
    }
    newVersion.setPaymentMode(currentVersion.getPaymentMode());
    newVersion.setPaymentCondition(currentVersion.getPaymentCondition());
    newVersion.setInvoicingDuration(currentVersion.getInvoicingDuration());
    newVersion.setInvoicingMomentSelect(currentVersion.getInvoicingMomentSelect());
    newVersion.setIsPeriodicInvoicing(currentVersion.getIsPeriodicInvoicing());
    newVersion.setAutomaticInvoicing(currentVersion.getAutomaticInvoicing());
    newVersion.setIsProratedInvoice(currentVersion.getIsProratedInvoice());
    newVersion.setIsProratedFirstInvoice(currentVersion.getIsProratedFirstInvoice());
    newVersion.setIsProratedLastInvoice(currentVersion.getIsProratedLastInvoice());
    newVersion.setDescription(currentVersion.getDescription());

    newVersion.setIsTacitRenewal(currentVersion.getIsTacitRenewal());
    newVersion.setRenewalDuration(currentVersion.getRenewalDuration());
    newVersion.setIsAutoEnableVersionOnRenew(currentVersion.getIsAutoEnableVersionOnRenew());

    newVersion.setIsWithEngagement(currentVersion.getIsWithEngagement());
    newVersion.setEngagementDuration(currentVersion.getEngagementDuration());

    newVersion.setIsWithPriorNotice(currentVersion.getIsWithPriorNotice());
    newVersion.setPriorNoticeDuration(currentVersion.getPriorNoticeDuration());

    newVersion.setEngagementStartFromVersion(currentVersion.getEngagementStartFromVersion());

    newVersion.setDoNotRenew(currentVersion.getDoNotRenew());

    List<ContractLine> lines =
        ModelHelper.copy(contractLineRepository, currentVersion.getContractLineList(), true);

    lines.stream()
        .sorted(Comparator.comparing(ContractLine::getSequence))
        .forEach(newVersion::addContractLineListItem);

    newVersion.setIsTimeProratedInvoice(currentVersion.getIsTimeProratedInvoice());
    newVersion.setIsVersionProratedInvoice(currentVersion.getIsVersionProratedInvoice());

    newVersion.setIsConsumptionBeforeEndDate(currentVersion.getIsConsumptionBeforeEndDate());
    newVersion.setIsConsumptionManagement(currentVersion.getIsConsumptionManagement());

    return newVersion;
  }

  public ContractVersion copy(Contract contract) {
    return copy(contract, true);
  }
}
