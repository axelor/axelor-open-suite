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
package com.axelor.apps.account.service.invoice.generator;

import com.axelor.apps.account.db.Account;
import com.axelor.apps.account.db.AccountingSituation;
import com.axelor.apps.account.db.FiscalPosition;
import com.axelor.apps.account.db.Invoice;
import com.axelor.apps.account.db.InvoiceLine;
import com.axelor.apps.account.db.TaxEquiv;
import com.axelor.apps.account.db.TaxLine;
import com.axelor.apps.account.db.repo.InvoiceLineRepository;
import com.axelor.apps.account.db.repo.InvoiceRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.account.service.AccountManagementAccountService;
import com.axelor.apps.account.service.FiscalPositionAccountService;
import com.axelor.apps.account.service.TaxAccountService;
import com.axelor.apps.account.service.accountingsituation.AccountingSituationService;
import com.axelor.apps.account.service.app.AppAccountService;
import com.axelor.apps.account.service.invoice.InvoiceToolService;
import com.axelor.apps.account.service.invoice.generator.line.InvoiceLineManagement;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Currency;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.Unit;
import com.axelor.apps.base.db.UnitConversion;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.db.repo.UnitConversionRepository;
import com.axelor.apps.base.service.CurrencyScaleService;
import com.axelor.apps.base.service.CurrencyService;
import com.axelor.apps.base.service.ProductCompanyService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.tax.OrderLineTaxService;
import com.axelor.apps.base.service.tax.TaxService;
import com.axelor.db.JPA;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.google.common.collect.Sets;
import java.lang.invoke.MethodHandles;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Classe de création de ligne de facture abstraite. */
public abstract class InvoiceLineGenerator extends InvoiceLineManagement {

  private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  protected CurrencyService currencyService;
  protected UnitConversionRepository unitConversionRepo;
  protected AppBaseService appBaseService;
  protected AppAccountService appAccountService;
  protected OrderLineTaxService orderLineTaxService;
  protected AccountManagementAccountService accountManagementService;
  protected ProductCompanyService productCompanyService;
  protected CurrencyScaleService currencyScaleService;
  protected TaxService taxService;
  protected AccountingSituationService accountingSituationService;
  protected FiscalPositionAccountService fiscalPositionAccountService;

  protected Invoice invoice;
  protected Product product;
  protected String productName;
  protected BigDecimal price;
  protected BigDecimal inTaxPrice;
  protected BigDecimal priceDiscounted;
  protected String description;
  protected BigDecimal qty;
  protected Unit unit;
  protected Set<TaxLine> taxLineSet;
  protected int sequence;
  protected LocalDate today;
  protected boolean isTaxInvoice;
  protected BigDecimal discountAmount;
  protected int discountTypeSelect;
  protected BigDecimal exTaxTotal;
  protected BigDecimal inTaxTotal;
  protected Integer typeSelect = 0;
  protected int currencyScale;
  protected int companyCurrencyScale;
  protected BigDecimal coefficient;

  public static final int DEFAULT_SEQUENCE = 0;

  protected InvoiceLineGenerator() {}

  protected InvoiceLineGenerator(Invoice invoice) {

    this.invoice = invoice;
    this.unitConversionRepo = Beans.get(UnitConversionRepository.class);
    this.appBaseService = Beans.get(AppBaseService.class);
    this.appAccountService = Beans.get(AppAccountService.class);
    this.orderLineTaxService = Beans.get(OrderLineTaxService.class);
    this.accountManagementService = Beans.get(AccountManagementAccountService.class);
    this.productCompanyService = Beans.get(ProductCompanyService.class);
    this.currencyScaleService = Beans.get(CurrencyScaleService.class);
    this.taxService = Beans.get(TaxAccountService.class);
    this.currencyService = Beans.get(CurrencyService.class);
    this.accountingSituationService = Beans.get(AccountingSituationService.class);
    this.fiscalPositionAccountService = Beans.get(FiscalPositionAccountService.class);
  }

  protected InvoiceLineGenerator(
      Invoice invoice,
      Product product,
      String productName,
      String description,
      BigDecimal qty,
      Unit unit,
      int sequence,
      boolean isTaxInvoice) {

    this(invoice);

    this.product = product;
    this.productName = productName;
    this.description = description;
    this.qty = qty;
    this.unit = unit;
    this.sequence = sequence;
    this.isTaxInvoice = isTaxInvoice;
    this.today = appAccountService.getTodayDate(invoice.getCompany());
    this.currencyScale = this.currencyScaleService.getScale(invoice);
    this.companyCurrencyScale = this.currencyScaleService.getCompanyScale(invoice);
  }

  protected InvoiceLineGenerator(
      Invoice invoice,
      Product product,
      String productName,
      BigDecimal price,
      BigDecimal inTaxPrice,
      BigDecimal priceDiscounted,
      String description,
      BigDecimal qty,
      Unit unit,
      Set<TaxLine> taxLineSet,
      int sequence,
      BigDecimal discountAmount,
      int discountTypeSelect,
      BigDecimal exTaxTotal,
      BigDecimal inTaxTotal,
      boolean isTaxInvoice) {

    this(invoice, product, productName, description, qty, unit, sequence, isTaxInvoice);

    this.price = price;
    this.inTaxPrice = inTaxPrice;
    this.priceDiscounted = priceDiscounted;
    this.taxLineSet = taxLineSet;
    this.discountTypeSelect = discountTypeSelect;
    this.discountAmount = discountAmount;
    this.exTaxTotal = this.currencyScaleService.getScaledValue(invoice, exTaxTotal);
    this.inTaxTotal = this.currencyScaleService.getScaledValue(invoice, inTaxTotal);
  }

  protected InvoiceLineGenerator(
      Invoice invoice,
      Product product,
      String productName,
      BigDecimal price,
      BigDecimal inTaxPrice,
      BigDecimal priceDiscounted,
      String description,
      BigDecimal qty,
      Unit unit,
      Set<TaxLine> taxLineSet,
      int sequence,
      BigDecimal discountAmount,
      int discountTypeSelect,
      BigDecimal exTaxTotal,
      BigDecimal inTaxTotal,
      boolean isTaxInvoice,
      int typeSelect) {
    this(
        invoice,
        product,
        productName,
        price,
        inTaxPrice,
        priceDiscounted,
        description,
        qty,
        unit,
        taxLineSet,
        sequence,
        discountAmount,
        discountTypeSelect,
        exTaxTotal,
        inTaxTotal,
        isTaxInvoice);
    this.typeSelect = typeSelect;
  }

  public Invoice getInvoice() {
    return invoice;
  }

  public void setInvoice(Invoice invoice) {
    this.invoice = invoice;
  }

  @Override
  public abstract List<InvoiceLine> creates() throws AxelorException;

  public void setProductAccount(InvoiceLine invoiceLine, Company company, boolean isPurchase)
      throws AxelorException {
    if (product != null) {
      invoiceLine.setProductCode((String) productCompanyService.get(product, "code", company));
      Account account =
          accountManagementService.getProductAccount(
              product,
              company,
              invoice.getFiscalPosition(),
              isPurchase,
              invoiceLine.getFixedAssets());
      invoiceLine.setAccount(account);
    } else if (invoice.getPartner() != null) {
      AccountingSituation accountingSituation =
          accountingSituationService.getAccountingSituation(invoice.getPartner(), company);
      if (accountingSituation != null) {
        Account account =
            isPurchase
                ? accountingSituation.getDefaultExpenseAccount()
                : accountingSituation.getDefaultIncomeAccount();
        FiscalPosition fiscalPosition = invoice.getFiscalPosition();
        if (account != null && fiscalPosition != null) {
          account = fiscalPositionAccountService.getAccount(fiscalPosition, account);
        }
        invoiceLine.setAccount(account);
        if (account != null && CollectionUtils.isNotEmpty(account.getDefaultTaxSet())) {
          taxLineSet = taxService.getTaxLineSet(account.getDefaultTaxSet(), today);
          if (fiscalPosition != null && CollectionUtils.isNotEmpty(taxLineSet)) {
            TaxEquiv taxEquiv =
                fiscalPositionAccountService.getTaxEquivFromOrToTaxSet(fiscalPosition, taxLineSet);
            if (taxEquiv != null) {
              taxLineSet = taxService.getTaxLineSet(taxEquiv.getToTaxSet(), today);
            }
          }
        }
      }
    }
  }

  public void setTaxEquiv(InvoiceLine invoiceLine) {
    TaxEquiv taxEquiv =
        fiscalPositionAccountService.getTaxEquivFromOrToTaxSet(
            invoice.getFiscalPosition(), taxLineSet);

    invoiceLine.setTaxEquiv(taxEquiv);
    invoiceLine.setVatExemptionReason(
        orderLineTaxService.resolveVatExemptionReason(
            invoice.getFiscalPosition(), taxEquiv, invoice.getPartner()));
  }

  /**
   * @return
   * @throws AxelorException
   */
  protected InvoiceLine createInvoiceLine() throws AxelorException {

    InvoiceLine invoiceLine = new InvoiceLine();
    boolean isPurchase = InvoiceToolService.isPurchase(invoice);
    Company company = invoice.getCompany();

    invoiceLine.setInvoice(invoice);

    invoiceLine.setProduct(product);

    invoiceLine.setProductName(productName);

    setProductAccount(invoiceLine, company, isPurchase);

    invoiceLine.setDescription(description);
    invoiceLine.setPrice(price);
    invoiceLine.setInTaxPrice(inTaxPrice);

    invoiceLine.setPriceDiscounted(priceDiscounted);
    invoiceLine.setUnit(unit);

    if (coefficient == null) {
      invoiceLine.setCoefficient(BigDecimal.ONE);
    } else {
      invoiceLine.setCoefficient(coefficient);
    }

    invoiceLine.setTypeSelect(typeSelect);

    if (CollectionUtils.isEmpty(taxLineSet)) {
      this.determineTaxLine();
      this.checkProductTaxLineSetAuthorizedOnAccount(invoiceLine);
    }

    setTaxEquiv(invoiceLine);

    if (CollectionUtils.isNotEmpty(taxLineSet)) {
      invoiceLine.setTaxLineSet(Sets.newHashSet(taxLineSet));
      invoiceLine.setTaxRate(taxService.getTotalTaxRateInPercentage(taxLineSet));
      invoiceLine.setTaxCode(taxService.computeTaxCode(taxLineSet));
    } else {
      invoiceLine.setTaxLineSet(new HashSet<>());
    }

    if ((exTaxTotal == null || inTaxTotal == null)) {
      this.computeTotal();
    }
    invoiceLine.setQty(
        qty.setScale(appBaseService.getNbDecimalDigitForQty(), RoundingMode.HALF_UP));
    invoiceLine.setExTaxTotal(exTaxTotal);
    invoiceLine.setInTaxTotal(inTaxTotal);

    this.computeCompanyTotal(invoiceLine, today);

    invoiceLine.setSequence(sequence);

    invoiceLine.setDiscountTypeSelect(discountTypeSelect);
    invoiceLine.setDiscountAmount(discountAmount);

    return invoiceLine;
  }

  public void determineTaxLine() throws AxelorException {

    if (product != null) {

      Company company = invoice.getCompany();
      FiscalPosition fiscalPosition = invoice.getFiscalPosition();

      taxLineSet =
          accountManagementService.getTaxLineSet(
              today, product, company, fiscalPosition, InvoiceToolService.isPurchase(invoice));
    }
  }

  public void computeTotal() {

    if (typeSelect == InvoiceLineRepository.TYPE_TITLE) {
      return;
    }

    BigDecimal taxRate = BigDecimal.ZERO;
    if (CollectionUtils.isNotEmpty(taxLineSet)) {
      taxRate = taxService.getTotalTaxRate(taxLineSet);
    }

    if (!invoice.getInAti()) {
      exTaxTotal =
          computeAmount(this.qty, this.priceDiscounted, this.currencyScale, this.coefficient);
      inTaxTotal =
          exTaxTotal
              .add(exTaxTotal.multiply(taxRate))
              .setScale(this.currencyScale, RoundingMode.HALF_UP);
    } else {
      inTaxTotal =
          computeAmount(this.qty, this.priceDiscounted, this.currencyScale, this.coefficient);
      exTaxTotal =
          inTaxTotal.divide(
              taxRate.add(BigDecimal.ONE), this.currencyScale, BigDecimal.ROUND_HALF_UP);
    }
  }

  public void computeCompanyTotal(InvoiceLine invoiceLine, LocalDate date) throws AxelorException {

    if (typeSelect == InvoiceLineRepository.TYPE_TITLE) {
      return;
    }

    Company company = invoice.getCompany();

    Currency companyCurrency = company.getCurrency();

    if (companyCurrency == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(AccountExceptionMessage.INVOICE_LINE_GENERATOR_2),
          company.getName());
    }

    invoiceLine.setCompanyExTaxTotal(
        currencyService
            .getAmountCurrencyConvertedAtDate(
                invoice.getCurrency(), companyCurrency, exTaxTotal, date)
            .setScale(this.companyCurrencyScale, RoundingMode.HALF_UP));

    invoiceLine.setCompanyInTaxTotal(
        currencyService
            .getAmountCurrencyConvertedAtDate(
                invoice.getCurrency(), companyCurrency, inTaxTotal, date)
            .setScale(this.companyCurrencyScale, RoundingMode.HALF_UP));
  }

  /**
   * Rembourser une ligne de facture.
   *
   * @param invoice La facture concernée.
   * @param invoiceLine La ligne de facture.
   * @return La ligne de facture de remboursement.
   */
  protected InvoiceLine refundInvoiceLine(InvoiceLine invoiceLine, boolean daysQty) {

    LOG.debug("Reimbursement of an invoice line (quantity = number of day ? {}).", daysQty);

    InvoiceLine refundInvoiceLine = JPA.copy(invoiceLine, true);

    refundInvoiceLine.setInvoice(invoice);

    BigDecimal quantity = invoiceLine.getQty();

    refundInvoiceLine.setQty(quantity.negate());

    LOG.debug("Quantity reimbursed : {}", refundInvoiceLine.getQty());

    refundInvoiceLine.setExTaxTotal(
        computeAmount(
            refundInvoiceLine.getQty(),
            refundInvoiceLine.getPrice(),
            this.currencyScale,
            this.coefficient));

    LOG.debug(
        "Reimbursement of the invoice line {} => amount W.T : {}",
        new Object[] {invoiceLine.getId(), refundInvoiceLine.getExTaxTotal()});

    return refundInvoiceLine;
  }

  protected InvoiceLine substractInvoiceLine(InvoiceLine invoiceLine1, InvoiceLine invoiceLine2) {

    InvoiceLine substract = JPA.copy(invoiceLine1, false);

    substract.setQty(invoiceLine1.getQty().add(invoiceLine2.getQty()));
    substract.setExTaxTotal(
        computeAmount(
            substract.getQty(), substract.getPrice(), this.currencyScale, this.coefficient));

    LOG.debug("Subtraction of two invoice lines: {}", substract);

    return substract;
  }

  /**
   * Convertir le prix d'une unité de départ vers une unité d'arrivée.
   *
   * @param price
   * @param startUnit
   * @param endUnit
   * @return Le prix converti
   */
  protected BigDecimal convertPrice(BigDecimal price, Unit startUnit, Unit endUnit) {

    BigDecimal convertPrice = convert(startUnit, endUnit, price);

    LOG.debug(
        "Price conversion {} {} : {} {}", new Object[] {price, startUnit, convertPrice, endUnit});

    return convertPrice;
  }

  /**
   * Récupérer la bonne unité.
   *
   * @param unit Unité de base.
   * @param displayUnit Unité à afficher.
   * @return L'unité à utiliser.
   */
  protected Unit unit(Unit unit, Unit displayUnit) {

    Unit resUnit = unit;

    if (displayUnit != null) {
      resUnit = displayUnit;
    }

    LOG.debug(
        "Get unit : Unit {}, Unit displayed {} : {}", new Object[] {unit, displayUnit, resUnit});

    return resUnit;
  }

  // HELPER

  /**
   * Convertir le prix d'une unité de départ version une unité d'arrivée.
   *
   * @param price
   * @param startUnit
   * @param endUnit
   * @return Le prix converti
   */
  protected BigDecimal convert(Unit startUnit, Unit endUnit, BigDecimal value) {

    if (value == null || startUnit == null || endUnit == null || startUnit.equals(endUnit)) {
      return value;
    } else {
      return value.multiply(convertCoef(startUnit, endUnit)).setScale(6, RoundingMode.HALF_UP);
    }
  }

  /**
   * Obtenir le coefficient de conversion d'une unité de départ vers une unité d'arrivée.
   *
   * @param startUnit
   * @param endUnit
   * @return Le coefficient de conversion.
   */
  protected BigDecimal convertCoef(Unit startUnit, Unit endUnit) {

    UnitConversion unitConversion =
        unitConversionRepo
            .all()
            .filter("self.startUnit = ?1 AND self.endUnit = ?2", startUnit, endUnit)
            .fetchOne();

    if (unitConversion != null) {
      return unitConversion.getCoef();
    } else {
      return BigDecimal.ONE;
    }
  }

  protected void checkProductTaxLineSetAuthorizedOnAccount(InvoiceLine invoiceLine)
      throws AxelorException {
    Account account = invoiceLine.getAccount();
    if (product == null
        || account == null
        || account.getIsTaxAuthorizedOnMoveLine()
        || CollectionUtils.isEmpty(taxLineSet)
        || invoice.getOperationSubTypeSelect() == InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE) {
      return;
    }

    for (TaxLine taxLine : taxLineSet) {
      if (taxLine.getValue().signum() != 0) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
            I18n.get(
                AccountExceptionMessage.ACCOUNT_MANAGEMENT_PRODUCT_TAX_NOT_AUTHORIZED_ON_ACCOUNT),
            taxLine.getTax().getCode(),
            product.getCode(),
            account.getCode());
      }
    }
  }
}
