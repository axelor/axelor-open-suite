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
package com.axelor.apps.supplychain.service.saleorderline;

import com.axelor.apps.account.db.Account;
import com.axelor.apps.account.db.FiscalPosition;
import com.axelor.apps.account.db.TaxLine;
import com.axelor.apps.account.service.AccountManagementAccountService;
import com.axelor.apps.account.service.TaxAccountService;
import com.axelor.apps.account.service.invoice.InvoiceLineCheckService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.Unit;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.ProductCompanyService;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.axelor.apps.sale.db.repo.SaleOrderLineRepository;
import com.axelor.apps.sale.db.repo.SaleOrderRepository;
import com.axelor.apps.sale.service.app.AppSaleService;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineCheckServiceImpl;
import com.axelor.apps.stock.db.StockLocation;
import com.axelor.apps.stock.db.StockMoveLine;
import com.axelor.apps.stock.db.repo.StockMoveLineRepository;
import com.axelor.apps.stock.db.repo.StockMoveRepository;
import com.axelor.apps.stock.service.StockLocationLineService;
import com.axelor.apps.supplychain.db.PackagingLine;
import com.axelor.apps.supplychain.db.repo.PackagingLineRepository;
import com.axelor.apps.supplychain.exception.SupplychainExceptionMessage;
import com.axelor.apps.supplychain.service.app.AppSupplychainService;
import com.axelor.common.ObjectUtils;
import com.axelor.i18n.I18n;
import com.google.inject.Inject;
import java.util.List;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;

public class SaleOrderLineCheckSupplychainServiceImpl extends SaleOrderLineCheckServiceImpl
    implements SaleOrderLineCheckSupplychainService {

  protected StockLocationLineService stockLocationLineService;
  protected AppSupplychainService appSupplychainService;
  protected TaxAccountService taxAccountService;
  protected PackagingLineRepository packagingLineRepository;
  protected StockMoveLineRepository stockMoveLineRepository;
  protected ProductCompanyService productCompanyService;
  protected AccountManagementAccountService accountManagementAccountService;
  protected InvoiceLineCheckService invoiceLineCheckService;

  @Inject
  public SaleOrderLineCheckSupplychainServiceImpl(
      AppSaleService appSaleService,
      StockLocationLineService stockLocationLineService,
      AppSupplychainService appSupplychainService,
      TaxAccountService taxAccountService,
      PackagingLineRepository packagingLineRepository,
      StockMoveLineRepository stockMoveLineRepository,
      ProductCompanyService productCompanyService,
      AccountManagementAccountService accountManagementAccountService,
      InvoiceLineCheckService invoiceLineCheckService) {
    super(appSaleService);
    this.stockLocationLineService = stockLocationLineService;
    this.appSupplychainService = appSupplychainService;
    this.taxAccountService = taxAccountService;
    this.packagingLineRepository = packagingLineRepository;
    this.stockMoveLineRepository = stockMoveLineRepository;
    this.productCompanyService = productCompanyService;
    this.accountManagementAccountService = accountManagementAccountService;
    this.invoiceLineCheckService = invoiceLineCheckService;
  }

  @Override
  public void productOnChangeCheck(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {
    super.productOnChangeCheck(saleOrderLine, saleOrder);
    checkStocks(saleOrderLine, saleOrder);
    checkTaxes(saleOrderLine);
    checkPurchasableLine(saleOrderLine, saleOrder);
  }

  @Override
  public void qtyOnChangeCheck(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {
    super.qtyOnChangeCheck(saleOrderLine, saleOrder);
    checkStocks(saleOrderLine, saleOrder);
  }

  @Override
  public void unitOnChangeCheck(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {
    super.unitOnChangeCheck(saleOrderLine, saleOrder);
    checkStocks(saleOrderLine, saleOrder);
  }

  @Override
  public void saleSupplySelectOnChangeCheck(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {
    checkStocks(saleOrderLine, saleOrder);
    checkPurchasableLine(saleOrderLine, saleOrder);
  }

  protected void checkPurchasableLine(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {
    Product product = saleOrderLine.getProduct();
    if (saleOrder != null
        && product != null
        && saleOrderLine.getSaleSupplySelect() == SaleOrderLineRepository.SALE_SUPPLY_PURCHASE
        && !((Boolean) productCompanyService.get(product, "purchasable", saleOrder.getCompany()))) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(SupplychainExceptionMessage.SO_LINE_PURCHASE_SUPPLY_PRODUCT_NOT_PURCHASABLE),
          product.getFullName());
    }
  }

  protected void checkStocks(SaleOrderLine saleOrderLine, SaleOrder saleOrder)
      throws AxelorException {

    if (!appSupplychainService.isApp("supplychain")
        || !appSupplychainService.getAppSupplychain().getCheckSaleStocks()) {
      return;
    }
    Product product = saleOrderLine.getProduct();
    StockLocation stockLocation = saleOrder.getStockLocation();
    Unit unit = saleOrderLine.getUnit();
    if (product == null
        || stockLocation == null
        || unit == null
        || saleOrderLine.getSaleSupplySelect() != SaleOrderLineRepository.SALE_SUPPLY_FROM_STOCK) {
      return;
    }
    stockLocationLineService.checkIfEnoughStock(
        stockLocation, product, unit, saleOrderLine.getQty());
  }

  protected void checkTaxes(SaleOrderLine saleOrderLine) throws AxelorException {
    if (saleOrderLine != null
        && ObjectUtils.notEmpty(saleOrderLine.getTaxLineSet())
        && taxAccountService.isNonDeductibleTaxesSet(saleOrderLine.getTaxLineSet())) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(
              SupplychainExceptionMessage
                  .SALE_ORDER_LINE_PRODUCT_WITH_NON_DEDUCTIBLE_TAX_NOT_AUTHORIZED));
    }
  }

  @Override
  public void checkLinkedPackagingLine(SaleOrderLine saleOrderLine) throws AxelorException {
    PackagingLine packagingLine =
        packagingLineRepository
            .all()
            .autoFlush(false)
            .filter("self.saleOrderLine = :saleOrderLine")
            .bind("saleOrderLine", saleOrderLine)
            .fetchOne();
    if (packagingLine != null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(SupplychainExceptionMessage.SALE_ORDER_LINE_LINKED_WITH_PACKAGING_LINE));
    }
  }

  @Override
  public void detachCanceledStockMoveLines(SaleOrderLine saleOrderLine) {
    List<StockMoveLine> stockMoveLineList =
        stockMoveLineRepository
            .all()
            .autoFlush(false)
            .filter(
                "self.saleOrderLine.id = :id AND (self.stockMove.statusSelect = :statusSelect OR self.plannedStockMove.statusSelect = :statusSelect)")
            .bind("id", saleOrderLine.getId())
            .bind("statusSelect", StockMoveRepository.STATUS_CANCELED)
            .fetch();
    if (!CollectionUtils.isEmpty(stockMoveLineList)) {
      for (StockMoveLine stockMoveLine : stockMoveLineList) {
        stockMoveLine.setSaleOrderLine(null);
      }
    }
  }

  @Override
  public void checkPurchasableSaleSupply(SaleOrder saleOrder) throws AxelorException {
    if (saleOrder.getStatusSelect() != SaleOrderRepository.STATUS_DRAFT_QUOTATION
        && !saleOrder.getOrderBeingEdited()) {
      return;
    }
    List<SaleOrderLine> saleOrderLineList = saleOrder.getSaleOrderLineList();
    if (CollectionUtils.isEmpty(saleOrderLineList)) {
      return;
    }
    for (SaleOrderLine saleOrderLine : saleOrderLineList) {
      checkPurchasableLine(saleOrderLine, saleOrder);
    }
  }

  @Override
  public String getTaxNotAuthorizedOnAccountMessage(
      SaleOrderLine saleOrderLine, SaleOrder saleOrder) throws AxelorException {
    Product product = saleOrderLine.getProduct();
    if (!appSaleService.isApp("account")
        || saleOrder == null
        || saleOrder.getCompany() == null
        || product == null) {
      return null;
    }

    Company company = saleOrder.getCompany();
    FiscalPosition fiscalPosition = saleOrder.getFiscalPosition();
    Set<TaxLine> taxLineSet = saleOrderLine.getTaxLineSet();
    // An empty tax line set is replaced by the product taxes when invoicing
    boolean isTaxLineSetFromProduct = CollectionUtils.isEmpty(taxLineSet);
    if (isTaxLineSetFromProduct) {
      taxLineSet =
          accountManagementAccountService.getTaxLineSet(
              appSaleService.getTodayDate(company), product, company, fiscalPosition, false);
    }
    if (CollectionUtils.isEmpty(taxLineSet)) {
      return null;
    }

    Account account;
    try {
      account =
          accountManagementAccountService.getProductAccount(
              product, company, fiscalPosition, false, false);
    } catch (AxelorException e) {
      // No sale account on the product: invoicing raises its own configuration error
      return null;
    }

    return invoiceLineCheckService.getTaxNotAuthorizedOnAccountMessage(
        taxLineSet, product, account, isTaxLineSetFromProduct);
  }
}
