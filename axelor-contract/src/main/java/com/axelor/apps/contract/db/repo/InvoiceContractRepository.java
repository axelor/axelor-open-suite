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

import com.axelor.apps.account.db.Invoice;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.contract.service.app.AppContractService;
import com.axelor.apps.supplychain.db.repo.InvoiceSupplychainRepository;
import com.axelor.inject.Beans;
import org.apache.commons.collections.CollectionUtils;

public class InvoiceContractRepository extends InvoiceSupplychainRepository {

  @Override
  protected boolean isPackManagementEnabled(Invoice invoice) {
    if (super.isPackManagementEnabled(invoice)) {
      return true;
    }
    return Beans.get(AppBaseService.class).isApp("contract")
        && isContractInvoice(invoice)
        && Beans.get(AppContractService.class).getAppContract().getIsPackManagement();
  }

  /**
   * The contract set is not filled yet when a merged invoice is first saved, so the contract origin
   * is also read from the invoice lines.
   */
  protected boolean isContractInvoice(Invoice invoice) {
    return CollectionUtils.isNotEmpty(invoice.getContractSet())
        || (invoice.getInvoiceLineList() != null
            && invoice.getInvoiceLineList().stream()
                .anyMatch(invoiceLine -> invoiceLine.getContractLine() != null));
  }
}
