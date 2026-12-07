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

import com.axelor.apps.bankpayment.db.BankReconciliation;
import com.axelor.apps.base.AxelorException;
import java.math.BigDecimal;
import java.util.Map;

public interface BankReconciliationQueryService {
  String getRequestMoveLines();

  String getRequestMoveLines(BigDecimal credit, BigDecimal debit);

  /**
   * Builds the move line filter for the reconciliation dashlet.
   *
   * @param onlyReconciledOnPeriod when true, returns only the move lines already reconciled (at
   *     least partially) within the reconciliation period, always restricted to the period even if
   *     "include other bank statements" is enabled. When false, returns the move lines still to
   *     reconcile (default behaviour).
   */
  String getRequestMoveLines(boolean onlyReconciledOnPeriod);

  Map<String, Object> getBindRequestMoveLine(BankReconciliation bankReconciliation)
      throws AxelorException;

  /**
   * Builds the filter of the move lines to reconcile dashlet, restricted to the direction opposite
   * to the selected bank reconciliation lines. The direction is bound through the
   * :selectedLinesBalanceSign parameter instead of being written in the filter, so that the dashlet
   * can be refreshed with a new selection without being reloaded.
   */
  String getRequestMoveLinesForSelectedLinesBalance();
}
