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
package com.axelor.apps.sale.service.saleorder;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.axelor.apps.sale.db.repo.SaleOrderLineRepository;
import com.axelor.apps.sale.db.repo.SaleOrderRepository;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineOnChangeService;
import com.google.inject.Inject;
import java.math.BigDecimal;
import java.util.Map;

public class SaleOrderSplitComputeServiceImpl implements SaleOrderSplitComputeService {

  protected final SaleOrderRepository saleOrderRepository;
  protected final SaleOrderLineRepository saleOrderLineRepository;
  protected final SaleOrderLineOnChangeService saleOrderLineOnChangeService;
  protected final SaleOrderComputeService saleOrderComputeService;

  @Inject
  public SaleOrderSplitComputeServiceImpl(
      SaleOrderRepository saleOrderRepository,
      SaleOrderLineRepository saleOrderLineRepository,
      SaleOrderLineOnChangeService saleOrderLineOnChangeService,
      SaleOrderComputeService saleOrderComputeService) {
    this.saleOrderRepository = saleOrderRepository;
    this.saleOrderLineRepository = saleOrderLineRepository;
    this.saleOrderLineOnChangeService = saleOrderLineOnChangeService;
    this.saleOrderComputeService = saleOrderComputeService;
  }

  @Override
  public BigDecimal computeAmountToOrder(SaleOrder saleOrder, Map<Long, BigDecimal> qtyToOrderMap)
      throws AxelorException {
    SaleOrder previewSaleOrder = saleOrderRepository.copy(saleOrder, false);
    for (SaleOrderLine saleOrderLine : saleOrder.getSaleOrderLineList()) {
      BigDecimal qtyToOrder = qtyToOrderMap.get(saleOrderLine.getId());
      if (qtyToOrder == null
          || qtyToOrder.signum() == 0
          || saleOrderLine.getTypeSelect() != SaleOrderLineRepository.TYPE_NORMAL) {
        continue;
      }
      SaleOrderLine previewSaleOrderLine = saleOrderLineRepository.copy(saleOrderLine, true);
      previewSaleOrderLine.setQty(qtyToOrder);
      previewSaleOrderLine.setOrderedQty(BigDecimal.ZERO);
      previewSaleOrderLine.setSaleOrder(null);
      saleOrderLineOnChangeService.qtyOnChange(previewSaleOrderLine, previewSaleOrder, null);
      previewSaleOrder.addSaleOrderLineListItem(previewSaleOrderLine);
    }
    saleOrderComputeService.computeSaleOrder(previewSaleOrder);
    return previewSaleOrder.getInAti()
        ? previewSaleOrder.getInTaxTotal()
        : previewSaleOrder.getExTaxTotal();
  }
}
