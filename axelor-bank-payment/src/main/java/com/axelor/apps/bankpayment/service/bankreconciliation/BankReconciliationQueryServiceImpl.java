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
package com.axelor.apps.bankpayment.service.bankreconciliation;

import com.axelor.apps.account.db.repo.AccountTypeRepository;
import com.axelor.apps.account.db.repo.MoveRepository;
import com.axelor.apps.bankpayment.db.BankPaymentConfig;
import com.axelor.apps.bankpayment.db.BankReconciliation;
import com.axelor.apps.bankpayment.service.config.BankPaymentConfigService;
import com.axelor.apps.base.AxelorException;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class BankReconciliationQueryServiceImpl implements BankReconciliationQueryService {

  protected BankPaymentConfigService bankPaymentConfigService;

  @Inject
  public BankReconciliationQueryServiceImpl(BankPaymentConfigService bankPaymentConfigService) {
    this.bankPaymentConfigService = bankPaymentConfigService;
  }

  @Override
  public String getRequestMoveLines() {
    return getRequestMoveLines(false);
  }

  @Override
  public String getRequestMoveLines(boolean onlyReconciledOnPeriod) {
    if (onlyReconciledOnPeriod) {
      // Only entries already reconciled (at least partially), always restricted to the period
      // even when "include other bank statements" is enabled.
      return "(self.move.statusSelect = :statusDaybook OR self.move.statusSelect = :statusAccounted)"
          + " AND self.move.company = :company"
          + " AND self.account.accountType.technicalTypeSelect = :accountType"
          + " AND abs(self.currencyAmount) > 0"
          + " AND (self.date BETWEEN :fromDate AND :toDate OR self.dueDate BETWEEN :fromDate AND :toDate)"
          + " AND (:journal IS NULL OR self.move.journal = :journal)"
          + " AND (:cashAccount IS NULL OR self.account = :cashAccount)"
          + " AND self.bankReconciledAmount > 0";
    }

    String query =
        "(self.move.statusSelect = :statusDaybook OR self.move.statusSelect = :statusAccounted)"
            + " AND self.move.company = :company"
            + " AND self.account.accountType.technicalTypeSelect = :accountType"
            + " AND abs(self.currencyAmount) > 0"
            + " AND (:includeOtherBankStatements IS TRUE OR (self.date BETWEEN :fromDate AND :toDate OR self.dueDate BETWEEN :fromDate AND :toDate))"
            + " AND (:journal IS NULL OR self.move.journal = :journal)"
            + " AND (:cashAccount IS NULL OR self.account = :cashAccount)"
            + " AND ((self.move.currency = :bankReconciliationCurrency AND self.bankReconciledAmount < abs(self.currencyAmount)) OR (self.move.currency != :bankReconciliationCurrency AND (self.bankReconciledAmount < (self.debit + self.credit))))";

    return query;
  }

  @Override
  public Map<String, Object> getBindRequestMoveLine(BankReconciliation bankReconciliation)
      throws AxelorException {
    Map<String, Object> params = new HashMap<>();
    BankPaymentConfig bankPaymentConfig =
        bankPaymentConfigService.getBankPaymentConfig(bankReconciliation.getCompany());

    params.put("statusDaybook", MoveRepository.STATUS_DAYBOOK);
    params.put("statusAccounted", MoveRepository.STATUS_ACCOUNTED);
    params.put("company", bankReconciliation.getCompany());
    params.put("accountType", AccountTypeRepository.TYPE_CASH);

    params.put("includeOtherBankStatements", bankReconciliation.getIncludeOtherBankStatements());

    int dateMargin = bankPaymentConfig.getBnkStmtAutoReconcileDateMargin();
    params.put(
        "fromDate",
        bankReconciliation.getFromDate() != null
            ? bankReconciliation.getFromDate().minusDays(dateMargin)
            : null);
    params.put(
        "toDate",
        bankReconciliation.getToDate() != null
            ? bankReconciliation.getToDate().plusDays(dateMargin)
            : null);

    params.put("journal", bankReconciliation.getJournal());

    params.put("cashAccount", bankReconciliation.getCashAccount());

    params.put("bankReconciliationCurrency", bankReconciliation.getCurrency());

    return params;
  }

  @Override
  public String getRequestMoveLines(BigDecimal credit, BigDecimal debit) {
    String query = getRequestMoveLines();
    if (credit.signum() > 0) {
      query = query.concat(" AND self.debit > 0");
    }
    if (debit.signum() > 0) {
      query = query.concat(" AND self.credit > 0");
    }
    return query;
  }

  @Override
  public String getRequestMoveLinesForSelectedLinesBalance() {
    return getRequestMoveLines()
        + " AND (:selectedLinesBalanceSign <= 0 OR self.debit > 0)"
        + " AND (:selectedLinesBalanceSign >= 0 OR self.credit > 0)";
  }
}
