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
package com.axelor.apps.production.service.operationorder;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.Unit;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.ProductCompanyService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.production.exceptions.ProductionExceptionMessage;
import com.axelor.i18n.I18n;
import com.axelor.studio.db.AppBase;
import com.google.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class OperationOrderOutsourceCostServiceImpl implements OperationOrderOutsourceCostService {

  protected final AppBaseService appBaseService;
  protected final ProductCompanyService productCompanyService;

  @Inject
  public OperationOrderOutsourceCostServiceImpl(
      AppBaseService appBaseService, ProductCompanyService productCompanyService) {
    this.appBaseService = appBaseService;
    this.productCompanyService = productCompanyService;
  }

  @Override
  public Unit getProductUnit(Product product) throws AxelorException {
    return Optional.ofNullable(product.getPurchasesUnit())
        .or(() -> Optional.ofNullable(product.getUnit()))
        .orElseThrow(
            () ->
                new AxelorException(
                    TraceBackRepository.CATEGORY_NO_VALUE,
                    I18n.get(ProductionExceptionMessage.PURCHASE_ORDER_NO_HOURS_UNIT)));
  }

  @Override
  public BigDecimal computeQty(Long duration, Unit productUnit) {
    AppBase appBase = appBaseService.getAppBase();

    if (List.of(appBase.getUnitDays(), appBase.getUnitHours(), appBase.getUnitMinutes())
        .contains(productUnit)) {
      long secondsInProductUnit;
      // Product is in unit day
      if (productUnit.equals(appBase.getUnitDays())) {
        secondsInProductUnit = 86400;
      }
      // Product is in unit hours
      else if (productUnit.equals(appBase.getUnitHours())) {
        secondsInProductUnit = 3600;
      }
      // Product is in unit minute
      else {
        secondsInProductUnit = 60;
      }
      return new BigDecimal(duration)
          .divide(
              BigDecimal.valueOf(secondsInProductUnit),
              appBaseService.getNbDecimalDigitForQty(),
              RoundingMode.HALF_UP);
    }

    return BigDecimal.ONE;
  }

  @Override
  public BigDecimal computeSubcontractingCost(
      Set<Product> productSet, long duration, Company company) throws AxelorException {
    BigDecimal subcontractingCost = BigDecimal.ZERO;
    for (Product product : productSet) {
      BigDecimal qty = computeQty(duration, getProductUnit(product));
      BigDecimal purchasePrice =
          company != null
              ? (BigDecimal) productCompanyService.get(product, "purchasePrice", company)
              : product.getPurchasePrice();
      subcontractingCost = subcontractingCost.add(qty.multiply(purchasePrice));
    }
    return subcontractingCost;
  }
}
