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
package com.axelor.apps.sale.service.saleorderline.tax;

import com.axelor.apps.account.db.FiscalPosition;
import com.axelor.apps.account.db.TaxEquiv;
import com.axelor.apps.account.db.TaxLine;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.service.tax.AccountManagementService;
import com.axelor.apps.base.service.tax.FiscalPositionService;
import com.axelor.apps.base.service.tax.OrderLineTaxService;
import com.axelor.apps.base.service.tax.TaxService;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.google.inject.Inject;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;

public class SaleOrderLineTaxServiceImpl implements SaleOrderLineTaxService {

  protected AccountManagementService accountManagementService;
  protected FiscalPositionService fiscalPositionService;
  protected OrderLineTaxService orderLineTaxService;
  protected TaxService taxService;

  @Inject
  public SaleOrderLineTaxServiceImpl(
      AccountManagementService accountManagementService,
      FiscalPositionService fiscalPositionService,
      OrderLineTaxService orderLineTaxService,
      TaxService taxService) {
    this.accountManagementService = accountManagementService;
    this.fiscalPositionService = fiscalPositionService;
    this.orderLineTaxService = orderLineTaxService;
    this.taxService = taxService;
  }

  @Override
  public Set<TaxLine> getTaxLineSet(SaleOrder saleOrder, SaleOrderLine saleOrderLine)
      throws AxelorException {

    return accountManagementService.getTaxLineSet(
        saleOrder.getCreationDate(),
        saleOrderLine.getProduct(),
        saleOrder.getCompany(),
        saleOrder.getFiscalPosition(),
        false);
  }

  @Override
  public Map<String, Object> setTaxEquiv(SaleOrder saleOrder, SaleOrderLine saleOrderLine)
      throws AxelorException {
    Map<String, Object> saleOrderLineMap = new HashMap<>();
    TaxEquiv previousTaxEquiv = saleOrderLine.getTaxEquiv();
    saleOrderLineMap.put("taxEquiv", null);
    saleOrderLineMap.put("vatExemptionReason", null);
    saleOrderLine.setTaxEquiv(null);
    saleOrderLine.setVatExemptionReason(null);
    if (saleOrder == null
        || saleOrder.getClientPartner() == null
        || CollectionUtils.isEmpty(saleOrderLine.getTaxLineSet())) {
      return saleOrderLineMap;
    }
    FiscalPosition fiscalPosition = saleOrder.getFiscalPosition();
    Set<TaxLine> taxLineSet =
        getTaxLineSetBeforeTaxEquiv(saleOrder, saleOrderLine, previousTaxEquiv);
    TaxEquiv taxEquiv = fiscalPositionService.getTaxEquivFromOrToTaxSet(fiscalPosition, taxLineSet);
    if (taxEquiv != null) {
      taxLineSet = taxService.getTaxLineSet(taxEquiv.getToTaxSet(), saleOrder.getCreationDate());
    }
    saleOrderLine.setTaxLineSet(taxLineSet);
    saleOrderLine.setTaxEquiv(taxEquiv);
    saleOrderLine.setVatExemptionReason(
        orderLineTaxService.resolveVatExemptionReason(
            fiscalPosition, taxEquiv, saleOrder.getClientPartner()));
    saleOrderLineMap.put("taxLineSet", taxLineSet);
    saleOrderLineMap.put("taxEquiv", taxEquiv);
    saleOrderLineMap.put("vatExemptionReason", saleOrderLine.getVatExemptionReason());
    return saleOrderLineMap;
  }

  protected Set<TaxLine> getTaxLineSetBeforeTaxEquiv(
      SaleOrder saleOrder, SaleOrderLine saleOrderLine, TaxEquiv taxEquiv) throws AxelorException {
    Set<TaxLine> taxLineSet = saleOrderLine.getTaxLineSet();
    if (taxEquiv == null
        || CollectionUtils.isEmpty(taxEquiv.getFromTaxSet())
        || !taxService.getTaxSet(taxLineSet).equals(taxEquiv.getToTaxSet())) {
      return taxLineSet;
    }
    return taxService.getTaxLineSet(taxEquiv.getFromTaxSet(), saleOrder.getCreationDate());
  }
}
