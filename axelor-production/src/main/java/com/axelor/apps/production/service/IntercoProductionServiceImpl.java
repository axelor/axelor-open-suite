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
package com.axelor.apps.production.service;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.tax.TaxService;
import com.axelor.apps.production.service.app.AppProductionService;
import com.axelor.apps.purchase.db.PurchaseOrderLine;
import com.axelor.apps.purchase.service.PurchaseOrderTypeSelectService;
import com.axelor.apps.purchase.service.config.PurchaseConfigService;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.axelor.apps.sale.service.saleorderline.product.SaleOrderLineOnProductChangeService;
import com.axelor.apps.supplychain.service.AnalyticLineModelService;
import com.axelor.apps.supplychain.service.IntercoServiceImpl;
import com.axelor.apps.supplychain.service.saleorder.SaleOrderStockLocationService;
import com.axelor.apps.supplychain.service.saleorder.SaleOrderSupplychainService;
import com.google.inject.Inject;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;

public class IntercoProductionServiceImpl extends IntercoServiceImpl {

  protected final AppProductionService appProductionService;
  protected final SaleOrderLineProductionService saleOrderLineProductionService;

  @Inject
  public IntercoProductionServiceImpl(
      PurchaseConfigService purchaseConfigService,
      AnalyticLineModelService analyticLineModelService,
      TaxService taxService,
      SaleOrderStockLocationService saleOrderStockLocationService,
      PurchaseOrderTypeSelectService purchaseOrderTypeSelectService,
      SaleOrderLineOnProductChangeService saleOrderLineOnProductChangeService,
      AppBaseService appBaseService,
      SaleOrderSupplychainService saleOrderSupplychainService,
      AppProductionService appProductionService,
      SaleOrderLineProductionService saleOrderLineProductionService) {
    super(
        purchaseConfigService,
        analyticLineModelService,
        taxService,
        saleOrderStockLocationService,
        purchaseOrderTypeSelectService,
        saleOrderLineOnProductChangeService,
        appBaseService,
        saleOrderSupplychainService);
    this.appProductionService = appProductionService;
    this.saleOrderLineProductionService = saleOrderLineProductionService;
  }

  @Override
  protected SaleOrderLine createIntercoSaleLineFromPurchaseLine(
      PurchaseOrderLine purchaseOrderLine, SaleOrder saleOrder) throws AxelorException {
    SaleOrderLine saleOrderLine =
        super.createIntercoSaleLineFromPurchaseLine(purchaseOrderLine, saleOrder);

    if (appProductionService.isApp("production")) {
      computeQtyToProduce(saleOrderLine, null);
    }

    return saleOrderLine;
  }

  protected void computeQtyToProduce(
      SaleOrderLine saleOrderLine, SaleOrderLine parentSaleOrderLine) {
    saleOrderLine.setQtyToProduce(
        saleOrderLineProductionService.computeQtyToProduce(saleOrderLine, parentSaleOrderLine));

    List<SaleOrderLine> subSaleOrderLineList = saleOrderLine.getSubSaleOrderLineList();
    if (CollectionUtils.isNotEmpty(subSaleOrderLineList)) {
      for (SaleOrderLine subSaleOrderLine : subSaleOrderLineList) {
        computeQtyToProduce(subSaleOrderLine, saleOrderLine);
      }
    }
  }
}
