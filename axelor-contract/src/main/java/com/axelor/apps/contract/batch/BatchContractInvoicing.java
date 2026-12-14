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
package com.axelor.apps.contract.batch;

import com.axelor.apps.account.db.Invoice;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.apps.contract.db.Contract;
import com.axelor.apps.contract.db.ContractBatch;
import com.axelor.apps.contract.db.repo.AbstractContractRepository;
import com.axelor.apps.contract.db.repo.ContractBatchRepository;
import com.axelor.apps.contract.db.repo.ContractRepository;
import com.axelor.apps.contract.service.ContractInvoicingService;
import com.axelor.apps.contract.translation.ITranslation;
import com.axelor.db.JPA;
import com.axelor.i18n.I18n;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.persistence.Query;
import org.apache.commons.collections.CollectionUtils;

public class BatchContractInvoicing extends BatchStrategy {

  protected ContractRepository contractRepository;
  protected ContractInvoicingService contractInvoicingService;
  protected ContractBatchRepository contractBatchRepository;

  @Inject
  public BatchContractInvoicing(
      ContractRepository contractRepository,
      ContractInvoicingService contractInvoicingService,
      ContractBatchRepository contractBatchRepository) {
    this.contractRepository = contractRepository;
    this.contractInvoicingService = contractInvoicingService;
    this.contractBatchRepository = contractBatchRepository;
  }

  public List<List<Long>> getIdsGroupedBy() {
    ContractBatch contractBatch = batch.getContractBatch();
    contractBatch = contractBatchRepository.find(contractBatch.getId());
    Integer targetTypeSelect = contractBatch.getTargetTypeSelect();
    boolean filterOnTargetType = targetTypeSelect != null && targetTypeSelect != 0;

    StringBuilder filter =
        new StringBuilder(
            "SELECT array_to_string(array_agg(self.id ORDER BY self.id), ',') "
                + "FROM contract_contract as self "
                + "WHERE self.is_invoicing_management IS TRUE "
                + "AND self.invoicing_date <= :invoicingDate "
                + "AND self.status_select != :closedContract "
                + "AND (SELECT automatic_invoicing FROM contract_contract_version WHERE contract_contract_version.id = self.current_contract_version) IS TRUE "
                + "AND (self.archived IS NULL OR self.archived = false) ");

    if (filterOnTargetType) {
      filter.append("AND self.target_type_select = :targetTypeSelect ");
    }

    filter.append(
        "GROUP BY self.invoiced_partner, self.invoicing_date, self.invoice_period_end_date, self.invoice_period_start_date, self.is_grouped_invoicing");

    Query query =
        JPA.em()
            .createNativeQuery(filter.toString())
            .setParameter("invoicingDate", contractBatch.getInvoicingDate())
            .setParameter("closedContract", AbstractContractRepository.CLOSED_CONTRACT);

    if (filterOnTargetType) {
      query.setParameter("targetTypeSelect", targetTypeSelect);
    }

    List<String> stringList = query.getResultList();
    return convertStringToLongList(stringList);
  }

  protected List<List<Long>> convertStringToLongList(List<String> stringList) {
    List<List<Long>> longList = new ArrayList<>();
    if (CollectionUtils.isNotEmpty(stringList)) {
      for (String list : stringList) {
        longList.add(
            Arrays.stream(list.split(","))
                .map(s -> Long.parseLong(s.trim()))
                .collect(Collectors.toList()));
      }
    }
    return longList;
  }

  protected List<Contract> findContractsInList(List<Long> contractList) {
    List<Contract> refindContractList = new ArrayList<>();
    for (Long id : contractList) {
      refindContractList.add(contractRepository.find(id));
    }
    return refindContractList;
  }

  @Transactional
  public Invoice invoiceContracts(List<Contract> contractList) throws AxelorException {
    if (contractList.size() == 1) {
      return contractInvoicingService.invoicingContract(contractList.get(0));
    }

    if (contractList.size() > 1) {
      return contractInvoicingService.invoicingContracts(contractList);
    }
    return null;
  }

  @Override
  protected void process() {
    int offset = 0;
    for (List<Long> idList : getIdsGroupedBy()) {
      ++offset;
      List<Contract> allContractsList = findContractsInList(idList);

      if (allContractsList.isEmpty()) {
        return;
      }

      Boolean isGroupedInvoicing = allContractsList.get(0).getIsGroupedInvoicing();
      List<List<Contract>> contractsToInvoice =
          isGroupedInvoicing
              ? List.of(allContractsList)
              : allContractsList.stream().map(List::of).collect(Collectors.toList());

      for (List<Contract> contractsList : contractsToInvoice) {
        try {
          Invoice invoice = invoiceContracts(contractsList);
          if (invoice != null) {
            invoice.addBatchSetItem(batchRepo.find(batch.getId()));
            incrementDone(contractsList);
          }
        } catch (AxelorException e) {
          incrementAnomaly(contractsList);
          TraceBackService.trace(
              new AxelorException(e, contractsList.get(0), e.getCategory()),
              "Contract invoicing batch",
              batch.getId());
        } catch (Exception e) {
          incrementAnomaly(contractsList);
          TraceBackService.trace(
              new AxelorException(
                  e, contractsList.get(0), TraceBackRepository.CATEGORY_INCONSISTENCY),
              "Contract invoicing batch",
              batch.getId());
        }
      }
      if (offset % getFetchLimit() == 0) {
        JPA.clear();
        findBatch();
      }
    }
  }

  protected void incrementDone(List<Contract> contractsList) {
    findBatch();
    for (Contract contract : contractsList) {
      contract = contractRepository.find(contract.getId());
      contract.addBatchSetItem(batch);
      super.incrementDone();
    }
  }

  protected void incrementAnomaly(List<Contract> contractsList) {
    findBatch();
    for (Contract contract : contractsList) {
      contract = contractRepository.find(contract.getId());
      contract.addBatchSetItem(batch);
      super.incrementAnomaly();
    }
  }

  @Override
  protected void stop() {
    super.stop();
    addComment(
        String.format(
            I18n.get(ITranslation.CONTRACT_BATCH_EXECUTION_RESULT),
            batch.getDone(),
            batch.getAnomaly()));
  }
}
