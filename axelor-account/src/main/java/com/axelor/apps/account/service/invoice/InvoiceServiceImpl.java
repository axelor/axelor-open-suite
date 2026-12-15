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
package com.axelor.apps.account.service.invoice;

import com.axelor.apps.account.db.Account;
import com.axelor.apps.account.db.AccountConfig;
import com.axelor.apps.account.db.FinancialDiscount;
import com.axelor.apps.account.db.FiscalPosition;
import com.axelor.apps.account.db.Invoice;
import com.axelor.apps.account.db.InvoiceLine;
import com.axelor.apps.account.db.InvoicePayment;
import com.axelor.apps.account.db.InvoiceTerm;
import com.axelor.apps.account.db.Move;
import com.axelor.apps.account.db.MoveLine;
import com.axelor.apps.account.db.PaymentCondition;
import com.axelor.apps.account.db.PaymentMode;
import com.axelor.apps.account.db.TaxNumber;
import com.axelor.apps.account.db.repo.AccountTypeRepository;
import com.axelor.apps.account.db.repo.InvoiceLineRepository;
import com.axelor.apps.account.db.repo.InvoiceRepository;
import com.axelor.apps.account.db.repo.MoveRepository;
import com.axelor.apps.account.db.repo.PaymentModeRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.account.service.app.AppAccountService;
import com.axelor.apps.account.service.config.AccountConfigService;
import com.axelor.apps.account.service.invoice.factory.CancelFactory;
import com.axelor.apps.account.service.invoice.factory.ValidateFactory;
import com.axelor.apps.account.service.invoice.factory.VentilateFactory;
import com.axelor.apps.account.service.invoice.generator.InvoiceGenerator;
import com.axelor.apps.account.service.invoice.generator.invoice.RefundInvoice;
import com.axelor.apps.account.service.invoice.print.InvoicePrintService;
import com.axelor.apps.account.service.move.MoveToolService;
import com.axelor.apps.account.service.note.InvoiceNoteService;
import com.axelor.apps.account.service.payment.invoice.payment.InvoicePaymentToolService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.AxelorMessageException;
import com.axelor.apps.base.db.BankDetails;
import com.axelor.apps.base.db.CancelReason;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Currency;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.PriceList;
import com.axelor.apps.base.db.TradingName;
import com.axelor.apps.base.db.repo.BankDetailsRepository;
import com.axelor.apps.base.db.repo.PriceListRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.apps.base.service.PartnerService;
import com.axelor.apps.base.service.administration.SequenceService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.auth.AuthUtils;
import com.axelor.auth.db.User;
import com.axelor.common.StringUtils;
import com.axelor.db.JPA;
import com.axelor.dms.db.DMSFile;
import com.axelor.dms.db.repo.DMSFileRepository;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.message.db.Template;
import com.axelor.message.service.TemplateMessageService;
import com.axelor.utils.ThrowConsumer;
import com.axelor.utils.helpers.ModelHelper;
import com.axelor.utils.helpers.StringHelper;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import java.lang.invoke.MethodHandles;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** InvoiceService est une classe implémentant l'ensemble des services de facturation. */
public class InvoiceServiceImpl extends InvoiceRepository implements InvoiceService {

  private final Logger log = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  protected ValidateFactory validateFactory;
  protected VentilateFactory ventilateFactory;
  protected CancelFactory cancelFactory;
  protected InvoiceRepository invoiceRepo;
  protected DMSFileRepository dmsFileRepository;
  protected AppAccountService appAccountService;
  protected PartnerService partnerService;
  protected InvoiceLineService invoiceLineService;
  protected AccountConfigService accountConfigService;
  protected MoveToolService moveToolService;
  protected AppBaseService appBaseService;
  protected InvoiceTermService invoiceTermService;
  protected InvoiceTermPfpService invoiceTermPfpService;
  protected TemplateMessageService templateMessageService;
  protected InvoiceTermFilterService invoiceTermFilterService;
  protected InvoicePrintService invoicePrintService;
  protected InvoiceTermPfpToolService invoiceTermPfpToolService;
  protected InvoiceCategoryService invoiceCategoryService;
  protected InvoiceNoteService invoiceNoteService;

  @Inject
  public InvoiceServiceImpl(
      ValidateFactory validateFactory,
      VentilateFactory ventilateFactory,
      CancelFactory cancelFactory,
      InvoiceRepository invoiceRepo,
      DMSFileRepository dmsFileRepository,
      AppAccountService appAccountService,
      PartnerService partnerService,
      InvoiceLineService invoiceLineService,
      AccountConfigService accountConfigService,
      MoveToolService moveToolService,
      InvoiceTermService invoiceTermService,
      InvoiceTermPfpService invoiceTermPfpService,
      AppBaseService appBaseService,
      TemplateMessageService templateMessageService,
      InvoiceTermFilterService invoiceTermFilterService,
      InvoicePrintService invoicePrintService,
      InvoiceTermPfpToolService invoiceTermPfpToolService,
      InvoiceCategoryService invoiceCategoryService,
      InvoiceNoteService invoiceNoteService) {

    this.validateFactory = validateFactory;
    this.ventilateFactory = ventilateFactory;
    this.cancelFactory = cancelFactory;
    this.invoiceRepo = invoiceRepo;
    this.dmsFileRepository = dmsFileRepository;
    this.appAccountService = appAccountService;
    this.partnerService = partnerService;
    this.invoiceLineService = invoiceLineService;
    this.accountConfigService = accountConfigService;
    this.moveToolService = moveToolService;
    this.invoiceTermService = invoiceTermService;
    this.invoiceTermPfpService = invoiceTermPfpService;
    this.appBaseService = appBaseService;
    this.templateMessageService = templateMessageService;
    this.invoiceTermFilterService = invoiceTermFilterService;
    this.invoicePrintService = invoicePrintService;
    this.invoiceTermPfpToolService = invoiceTermPfpToolService;
    this.invoiceCategoryService = invoiceCategoryService;
    this.invoiceNoteService = invoiceNoteService;
  }

  // WKF

  /**
   * Fonction permettant de calculer l'intégralité d'une facture :
   *
   * <ul>
   *   <li>Détermine les taxes;
   *   <li>Détermine la TVA;
   *   <li>Détermine les totaux.
   * </ul>
   *
   * (Transaction)
   *
   * @param invoice Une facture.
   * @throws AxelorException
   */
  @Override
  public Map<String, Object> compute(final Invoice invoice) throws AxelorException {

    log.debug("Invoice computation");

    InvoiceGenerator invoiceGenerator =
        new InvoiceGenerator() {

          @Override
          public Invoice generate() throws AxelorException {

            List<InvoiceLine> invoiceLines = new ArrayList<InvoiceLine>();
            if (invoice.getInvoiceLineList() != null) {
              invoiceLines.addAll(invoice.getInvoiceLineList());
            }

            populate(invoice, invoiceLines);

            return invoice;
          }
        };

    Invoice invoice1 = invoiceGenerator.generate();
    Map<String, Object> invoiceMap = this.getComputeInvoiceMap(invoice1);

    if (invoice.getOperationSubTypeSelect() != InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE
        && invoice1.getAdvancePaymentInvoiceSet() == null) {
      invoice1.setAdvancePaymentInvoiceSet(this.getDefaultAdvancePaymentInvoice(invoice1));
      invoiceMap.put("advancePaymentInvoiceSet", invoice1.getAdvancePaymentInvoiceSet());
    }

    return invoiceMap;
  }

  protected Map<String, Object> getComputeInvoiceMap(Invoice invoice) {
    Map<String, Object> invoiceMap = new HashMap<>();

    invoiceMap.put("invoiceLineList", invoice.getInvoiceLineList());
    invoiceMap.put("invoiceLineTaxList", invoice.getInvoiceLineTaxList());
    invoiceMap.put("invoiceTermList", invoice.getInvoiceTermList());
    invoiceMap.put("exTaxTotal", invoice.getExTaxTotal());
    invoiceMap.put("taxTotal", invoice.getTaxTotal());
    invoiceMap.put("inTaxTotal", invoice.getInTaxTotal());
    invoiceMap.put("companyExTaxTotal", invoice.getCompanyExTaxTotal());
    invoiceMap.put("companyTaxTotal", invoice.getCompanyTaxTotal());
    invoiceMap.put("companyInTaxTotal", invoice.getCompanyInTaxTotal());
    invoiceMap.put("companyInTaxTotalRemaining", invoice.getCompanyInTaxTotalRemaining());
    invoiceMap.put("amountRemaining", invoice.getAmountRemaining());
    invoiceMap.put("hasPendingPayments", invoice.getHasPendingPayments());

    return invoiceMap;
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void validateAndVentilate(Invoice invoice) throws AxelorException {
    validate(invoice);
    if (invoice.getOperationSubTypeSelect() != InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE) {
      ventilate(invoice);
    }
  }

  /**
   * Validation d'une facture. (Transaction)
   *
   * @param invoice Une facture.
   * @throws AxelorException
   */
  @Override
  public void validate(Invoice invoice) throws AxelorException {
    if (invoice.getStatusSelect() == null
        || invoice.getStatusSelect() != InvoiceRepository.STATUS_DRAFT) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_VALIDATE_WRONG_STATUS));
    }
    validateProcess(invoice);
    if (invoice.getOperationSubTypeSelect() != InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE
        && invoice.getInvoiceAutomaticMailOnValidate()) {
      sendMail(invoice, invoice.getInvoiceMessageTemplateOnValidate());
    }
    invoiceCategoryService.setInvoiceCategory(invoice);
  }

  @Transactional(rollbackOn = {Exception.class})
  protected void validateProcess(Invoice invoice) throws AxelorException {
    log.debug("Invoice validation");

    compute(invoice);

    validateFactory.getValidator(invoice).process();

    // if the invoice is an advance payment invoice, we also "ventilate" it
    // without creating the move
    if (invoice.getOperationSubTypeSelect() == InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE) {
      ventilate(invoice);
    }
  }

  /**
   * Ventilation comptable d'une facture. (Transaction)
   *
   * @param invoice Une facture.
   * @throws AxelorException
   */
  @Override
  public void ventilate(Invoice invoice) throws AxelorException {
    invoiceCategoryService.setInvoiceCategory(invoice);
    checkInvoiceCategory(invoice);
    ventilateProcess(invoice);
    int operationTypeSelect = invoice.getOperationTypeSelect();
    if (invoice.getInvoiceAutomaticMail()
        && operationTypeSelect != InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE
        && operationTypeSelect != InvoiceRepository.OPERATION_TYPE_SUPPLIER_REFUND) {
      sendMail(invoice, invoice.getInvoiceMessageTemplate());
    }
    if (operationTypeSelect == InvoiceRepository.OPERATION_TYPE_CLIENT_SALE
        || operationTypeSelect == InvoiceRepository.OPERATION_TYPE_CLIENT_REFUND) {
      invoiceNoteService.generateInvoiceNote(invoice);
    }
  }

  protected void checkInvoiceCategory(Invoice invoice) throws AxelorException {
    AccountConfig accountConfig = accountConfigService.getAccountConfig(invoice.getCompany());
    if (accountConfig.getDisplayItemsCategoriesOnPrinting()
        && StringUtils.isBlank(invoice.getInvoiceCategorySelect())) {
      throw new AxelorException(
          invoice,
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(AccountExceptionMessage.INVOICE_CATEGORY_MISSING));
    }
  }

  @Transactional(rollbackOn = {Exception.class})
  protected void ventilateProcess(Invoice invoice) throws AxelorException {

    this.checkPreconditions(invoice);
    this.computeEstimatedPaymentDate(invoice);

    log.debug("Ventilation of the invoice {}", invoice.getInvoiceId());

    ventilateFactory.getVentilator(invoice).process();

    invoiceRepo.save(invoice);
    resyncDmsHomeFolderName(invoice);
    if (this.checkEnablePDFGenerationOnVentilation(invoice)) {
      invoicePrintService.printAndSave(
          invoice,
          InvoiceRepository.REPORT_TYPE_ORIGINAL_INVOICE,
          accountConfigService.getInvoicePrintTemplate(invoice.getCompany()),
          null,
          true);
    }
  }

  protected void resyncDmsHomeFolderName(Invoice invoice) {
    DMSFile dmsHome = dmsFileRepository.findHomeByRelated(invoice);
    String invoiceId = invoice.getInvoiceId();

    if (dmsHome == null
        || StringUtils.isBlank(invoiceId)
        || Objects.equals(dmsHome.getFileName(), invoiceId)) {
      return;
    }

    dmsHome.setFileName(invoiceId);
    dmsFileRepository.save(dmsHome);
  }

  @Override
  public void checkPreconditions(Invoice invoice) throws AxelorException {
    if (invoice.getStatusSelect() == null
        || invoice.getStatusSelect() != InvoiceRepository.STATUS_VALIDATED) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_VENTILATE_WRONG_STATUS));
    }

    if (invoice.getPaymentCondition() == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(AccountExceptionMessage.INVOICE_GENERATOR_3),
          I18n.get(BaseExceptionMessage.EXCEPTION));
    }

    if (invoice.getPaymentMode() == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(AccountExceptionMessage.INVOICE_GENERATOR_4),
          I18n.get(BaseExceptionMessage.EXCEPTION));
    }

    if (CollectionUtils.isNotEmpty(invoice.getPaymentCondition().getPaymentConditionLineList())
        && invoice.getPaymentCondition().getPaymentConditionLineList().size() > 1
        && !appAccountService.getAppAccount().getAllowMultiInvoiceTerms()) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_INVOICE_TERM_MULTIPLE_LINES_NO_MULTI));
    }

    for (InvoiceLine invoiceLine : invoice.getInvoiceLineList()) {
      Account account = invoiceLine.getAccount();

      if (invoiceLine.getAccount() == null
          && (invoiceLine.getTypeSelect() == InvoiceLineRepository.TYPE_NORMAL)
          && invoice.getOperationSubTypeSelect() != InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE) {
        throw new AxelorException(
            invoice,
            TraceBackRepository.CATEGORY_MISSING_FIELD,
            I18n.get(AccountExceptionMessage.VENTILATE_STATE_6),
            invoiceLine.getProductName());
      }

      if (account != null
          && !account.getAnalyticDistributionAuthorized()
          && (invoiceLine.getAnalyticDistributionTemplate() != null
              || !CollectionUtils.isEmpty(invoiceLine.getAnalyticMoveLineList()))) {
        throw new AxelorException(
            invoice,
            TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
            I18n.get(AccountExceptionMessage.VENTILATE_STATE_7));
      }
    }

    if (invoice.getFinancialDiscount() != null && InvoiceToolService.isMultiCurrency(invoice)) {
      String message;

      if (InvoiceToolService.isPurchase(invoice)) {
        message = AccountExceptionMessage.INVOICE_MULTI_CURRENCY_FINANCIAL_DISCOUNT_PURCHASE;
      } else {
        message = AccountExceptionMessage.INVOICE_MULTI_CURRENCY_FINANCIAL_DISCOUNT_SALE;
      }

      throw new AxelorException(
          invoice, TraceBackRepository.CATEGORY_INCONSISTENCY, I18n.get(message));
    }

    if (this.checkEnablePDFGenerationOnVentilation(invoice)) {
      invoicePrintService.checkPrintingSettings(invoice);
    }
  }

  /**
   * Annuler une facture. (Transaction)
   *
   * @param invoice Une facture.
   * @throws AxelorException
   */
  @Transactional(rollbackOn = {Exception.class})
  @Override
  public void cancel(Invoice invoice) throws AxelorException {
    List<Integer> authorizedStatus = new ArrayList<>();
    authorizedStatus.add(InvoiceRepository.STATUS_DRAFT);
    authorizedStatus.add(InvoiceRepository.STATUS_VALIDATED);
    if (invoice.getStatusSelect() == null
        || !authorizedStatus.contains(invoice.getStatusSelect())) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_CANCEL_WRONG_STATUS));
    }
    log.debug("Canceling invoice {}", invoice.getInvoiceId());

    cancelFactory.getCanceller(invoice).process();

    invoiceRepo.save(invoice);
  }

  @Transactional(rollbackOn = {Exception.class})
  @Override
  public void backToDraft(Invoice invoice) throws AxelorException {
    if (invoice.getStatusSelect() == null
        || invoice.getStatusSelect() != InvoiceRepository.STATUS_CANCELED) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_DRAFT_WRONG_STATUS));
    }
    invoice.setStatusSelect(InvoiceRepository.STATUS_DRAFT);
  }

  protected void sendMail(Invoice invoice, Template template) {
    // send message
    try {
      templateMessageService.generateAndSendMessage(invoice, template);
    } catch (Exception e) {
      TraceBackService.trace(
          new AxelorMessageException(e, invoice, TraceBackRepository.CATEGORY_CONFIGURATION_ERROR));
    }
  }

  /**
   * Procédure permettant d'impacter la case à cocher "Passage à l'huissier" sur l'écriture de
   * facture. (Transaction)
   *
   * @param invoice Une facture
   */
  @Override
  @Transactional
  public void usherProcess(Invoice invoice) {
    Move move = invoice.getMove();

    if (move != null) {
      if (invoice.getUsherPassageOk()) {
        for (MoveLine moveLine : move.getMoveLineList()) {
          moveLine.setUsherPassageOk(true);
        }
      } else {
        for (MoveLine moveLine : move.getMoveLineList()) {
          moveLine.setUsherPassageOk(false);
        }
      }

      Beans.get(MoveRepository.class).save(move);
    }
  }

  @Override
  public String checkNotImputedRefunds(Invoice invoice) throws AxelorException {
    AccountConfig accountConfig = accountConfigService.getAccountConfig(invoice.getCompany());
    if (!accountConfig.getAutoReconcileOnInvoice()) {
      if (invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_CLIENT_SALE) {
        long clientRefundsAmount =
            getRefundsAmount(
                invoice.getPartner().getId(),
                InvoiceRepository.OPERATION_TYPE_CLIENT_REFUND,
                invoice.getOperationSubTypeSelect());

        if (clientRefundsAmount > 0) {
          return I18n.get(AccountExceptionMessage.INVOICE_NOT_IMPUTED_CLIENT_REFUNDS);
        }
      }

      if (invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE) {
        long supplierRefundsAmount =
            getRefundsAmount(
                invoice.getPartner().getId(),
                InvoiceRepository.OPERATION_TYPE_SUPPLIER_REFUND,
                invoice.getOperationSubTypeSelect());

        if (supplierRefundsAmount > 0) {
          return I18n.get(AccountExceptionMessage.INVOICE_NOT_IMPUTED_SUPPLIER_REFUNDS);
        }
      }
    }

    return null;
  }

  protected long getRefundsAmount(Long partnerId, int refundType, int operationSubTypeSelect) {
    return invoiceRepo
        .all()
        .filter(
            "self.partner.id = ?"
                + " AND self.operationTypeSelect = ?"
                + " AND self.statusSelect = ?"
                + " AND self.amountRemaining > 0"
                + " AND self.operationSubTypeSelect = ?",
            partnerId,
            refundType,
            InvoiceRepository.STATUS_VENTILATED,
            operationSubTypeSelect == InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE
                ? InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE
                : InvoiceRepository.OPERATION_SUB_TYPE_DEFAULT)
        .count();
  }

  /**
   * Créer un avoir.
   *
   * <p>Un avoir est une facture "inversée". Tout le montant sont opposés à la facture originale.
   *
   * @param invoice
   * @return
   * @throws AxelorException
   */
  @Override
  @Transactional(rollbackOn = {Exception.class})
  public Invoice createRefund(Invoice invoice) throws AxelorException {

    boolean isValidatedAdvancePayment =
        invoice.getStatusSelect() == InvoiceRepository.STATUS_VALIDATED
            && invoice.getOperationSubTypeSelect() == InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE;
    if (invoice.getStatusSelect() != InvoiceRepository.STATUS_VENTILATED
        && !isValidatedAdvancePayment) {
      throw new AxelorException(
          invoice,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.INVOICE_CREATE_REFUND_WRONG_STATUS));
    }

    Invoice refund = new RefundInvoice(invoice).generate();
    invoice.addRefundInvoiceListItem(refund);
    invoiceRepo.save(invoice);

    return refund;
  }

  @Override
  public void setDraftSequence(Invoice invoice) throws AxelorException {

    if (invoice.getId() != null && Strings.isNullOrEmpty(invoice.getInvoiceId())) {
      invoice.setInvoiceId(Beans.get(SequenceService.class).getDraftSequenceNumber(invoice));
    }
  }

  public Invoice mergeInvoiceProcess(
      List<Invoice> invoiceList,
      Company company,
      Currency currency,
      Partner partner,
      Partner contactPartner,
      PriceList priceList,
      PaymentMode paymentMode,
      PaymentCondition paymentCondition,
      TradingName tradingName,
      FiscalPosition fiscalPosition)
      throws AxelorException {
    Invoice invoiceMerged =
        mergeInvoice(
            invoiceList,
            company,
            currency,
            partner,
            contactPartner,
            priceList,
            paymentMode,
            paymentCondition,
            tradingName,
            fiscalPosition);
    deleteOldInvoices(invoiceList);
    return invoiceMerged;
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public Invoice mergeInvoice(
      List<Invoice> invoiceList,
      Company company,
      Currency currency,
      Partner partner,
      Partner contactPartner,
      PriceList priceList,
      PaymentMode paymentMode,
      PaymentCondition paymentCondition,
      TradingName tradingName,
      FiscalPosition fiscalPosition)
      throws AxelorException {
    StringBuilder numSeq = new StringBuilder();
    StringBuilder externalRef = new StringBuilder();
    for (Invoice invoiceLocal : invoiceList) {
      if (numSeq.length() > 0) {
        numSeq.append("-");
      }
      if (invoiceLocal.getInternalReference() != null) {
        numSeq.append(invoiceLocal.getInternalReference());
      }

      if (externalRef.length() > 0) {
        externalRef.append("|");
      }
      if (invoiceLocal.getExternalReference() != null) {
        externalRef.append(invoiceLocal.getExternalReference());
      }
    }

    int operationType =
        invoiceList.stream()
            .map(Invoice::getOperationTypeSelect)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(InvoiceRepository.OPERATION_TYPE_CLIENT_SALE);
    InvoiceGenerator invoiceGenerator =
        new InvoiceGenerator(
            operationType,
            company,
            paymentCondition,
            paymentMode,
            partnerService.getInvoicingAddress(partner),
            partner,
            contactPartner,
            currency,
            priceList,
            numSeq.toString(),
            externalRef.toString(),
            null,
            null,
            tradingName,
            null,
            null) {

          @Override
          public Invoice generate() throws AxelorException {

            return super.createInvoiceHeader();
          }
        };
    Invoice invoiceMerged = invoiceGenerator.generate();
    invoiceMerged.setFiscalPosition(fiscalPosition);
    List<InvoiceLine> invoiceLines = this.getInvoiceLinesFromInvoiceList(invoiceList);
    invoiceGenerator.populate(invoiceMerged, invoiceLines);
    this.setInvoiceForInvoiceLines(invoiceLines, invoiceMerged);
    invoiceRepo.save(invoiceMerged);
    return invoiceMerged;
  }

  public Invoice mergeInvoiceProcess(
      List<Invoice> invoiceList,
      Company company,
      Currency currency,
      Partner partner,
      Partner contactPartner,
      PriceList priceList,
      PaymentMode paymentMode,
      PaymentCondition paymentCondition,
      TradingName tradingName,
      FiscalPosition fiscalPosition,
      String supplierInvoiceNb,
      LocalDate originDate)
      throws AxelorException {
    Invoice invoiceMerged =
        mergeInvoice(
            invoiceList,
            company,
            currency,
            partner,
            contactPartner,
            priceList,
            paymentMode,
            paymentCondition,
            tradingName,
            fiscalPosition,
            supplierInvoiceNb,
            originDate);
    deleteOldInvoices(invoiceList);
    return invoiceMerged;
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public Invoice mergeInvoice(
      List<Invoice> invoiceList,
      Company company,
      Currency currency,
      Partner partner,
      Partner contactPartner,
      PriceList priceList,
      PaymentMode paymentMode,
      PaymentCondition paymentCondition,
      TradingName tradingName,
      FiscalPosition fiscalPosition,
      String supplierInvoiceNb,
      LocalDate originDate)
      throws AxelorException {
    StringBuilder numSeq = new StringBuilder();
    StringBuilder externalRef = new StringBuilder();
    for (Invoice invoiceLocal : invoiceList) {
      if (numSeq.length() > 0) {
        numSeq.append("-");
      }
      if (invoiceLocal.getInternalReference() != null) {
        numSeq.append(invoiceLocal.getInternalReference());
      }

      if (externalRef.length() > 0) {
        externalRef.append("|");
      }
      if (invoiceLocal.getExternalReference() != null) {
        externalRef.append(invoiceLocal.getExternalReference());
      }
    }

    int operationType =
        invoiceList.stream()
            .map(Invoice::getOperationTypeSelect)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE);
    InvoiceGenerator invoiceGenerator =
        new InvoiceGenerator(
            operationType,
            company,
            paymentCondition,
            paymentMode,
            partnerService.getInvoicingAddress(partner),
            partner,
            contactPartner,
            currency,
            priceList,
            numSeq.toString(),
            externalRef.toString(),
            null,
            null,
            tradingName,
            null,
            null) {

          @Override
          public Invoice generate() throws AxelorException {

            return super.createInvoiceHeader();
          }
        };
    Invoice invoiceMerged = invoiceGenerator.generate();
    invoiceMerged.setFiscalPosition(fiscalPosition);
    invoiceMerged.setSupplierInvoiceNb(supplierInvoiceNb);
    invoiceMerged.setOriginDate(originDate);
    List<InvoiceLine> invoiceLines = this.getInvoiceLinesFromInvoiceList(invoiceList);
    invoiceGenerator.populate(invoiceMerged, invoiceLines);
    this.setInvoiceForInvoiceLines(invoiceLines, invoiceMerged);
    invoiceTermService.computeInvoiceTerms(invoiceMerged);
    invoiceRepo.save(invoiceMerged);
    return invoiceMerged;
  }

  @Override
  @Transactional
  public void deleteOldInvoices(List<Invoice> invoiceList) {
    for (Invoice invoicetemp : invoiceList) {
      invoicetemp.setStatusSelect(InvoiceRepository.STATUS_CANCELED);
      invoiceRepo.remove(invoicetemp);
    }
  }

  @Override
  public List<InvoiceLine> getInvoiceLinesFromInvoiceList(List<Invoice> invoiceList) {
    List<InvoiceLine> invoiceLines = new ArrayList<InvoiceLine>();
    int countLine = 1;
    for (Invoice invoice : invoiceList) {
      List<InvoiceLine> sortedInvoiceLineList = new ArrayList<>(invoice.getInvoiceLineList());
      sortedInvoiceLineList.sort(Comparator.comparing(InvoiceLine::getSequence));
      for (InvoiceLine invoiceLine : sortedInvoiceLineList) {
        invoiceLine.setSequence(countLine * 10);
        invoiceLines.add(invoiceLine);
        countLine++;
      }
    }
    return invoiceLines;
  }

  @Override
  public void setInvoiceForInvoiceLines(List<InvoiceLine> invoiceLines, Invoice invoice) {
    for (InvoiceLine invoiceLine : invoiceLines) {
      invoiceLine.setInvoice(invoice);
    }
  }

  /**
   * Méthode permettant de récupérer la facture depuis une ligne d'écriture de facture ou une ligne
   * d'écriture de rejet de facture
   *
   * @param moveLine Une ligne d'écriture de facture ou une ligne d'écriture de rejet de facture
   * @return La facture trouvée
   */
  @Override
  public Invoice getInvoice(MoveLine moveLine) {
    Invoice invoice = null;
    if (moveLine.getMove().getRejectOk()) {
      invoice = moveLine.getInvoiceReject();
    } else {
      invoice = moveLine.getMove().getInvoice();
    }
    return invoice;
  }

  @Override
  public String createAdvancePaymentInvoiceSetDomain(Invoice invoice) throws AxelorException {
    Set<Invoice> invoices = getDefaultAdvancePaymentInvoice(invoice);
    String domain = "self.id IN (" + StringHelper.getIdListString(invoices) + ")";

    return domain;
  }

  @Override
  public Set<Invoice> getDefaultAdvancePaymentInvoice(Invoice invoice) throws AxelorException {
    Set<Invoice> advancePaymentInvoices;

    Company company = invoice.getCompany();
    Currency currency = invoice.getCurrency();
    Partner partner = invoice.getPartner();
    if (company == null || currency == null || partner == null) {
      return new HashSet<>();
    }
    String filter = writeGeneralFilterForAdvancePayment();
    filter +=
        " AND self.partner = :_partner "
            + "AND self.currency = :_currency "
            + "AND self.internalReference IS NULL";

    advancePaymentInvoices =
        new HashSet<>(
            invoiceRepo
                .all()
                .filter(filter)
                .bind("_status", InvoiceRepository.STATUS_VALIDATED)
                .bind("_operationSubType", InvoiceRepository.OPERATION_SUB_TYPE_ADVANCE)
                .bind(
                    "_operationType",
                    InvoiceToolService.isPurchase(invoice)
                        ? InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE
                        : InvoiceRepository.OPERATION_TYPE_CLIENT_SALE)
                .bind("_partner", partner)
                .bind("_currency", currency)
                .fetch());
    filterAdvancePaymentInvoice(invoice, advancePaymentInvoices);
    return advancePaymentInvoices;
  }

  @Override
  public void filterAdvancePaymentInvoice(Invoice invoice, Set<Invoice> advancePaymentInvoices)
      throws AxelorException {
    Iterator<Invoice> advPaymentInvoiceIt = advancePaymentInvoices.iterator();
    while (advPaymentInvoiceIt.hasNext()) {
      Invoice candidateAdvancePayment = advPaymentInvoiceIt.next();
      if (removeBecauseOfTotalAmount(invoice, candidateAdvancePayment)
          || removeBecauseOfAmountRemaining(invoice, candidateAdvancePayment)) {
        advPaymentInvoiceIt.remove();
      }
    }
  }

  protected boolean removeBecauseOfTotalAmount(Invoice invoice, Invoice candidateAdvancePayment)
      throws AxelorException {
    if (accountConfigService
        .getAccountConfig(invoice.getCompany())
        .getGenerateMoveForInvoicePayment()) {
      return false;
    }
    BigDecimal invoiceTotal = invoice.getInTaxTotal();
    List<InvoicePayment> invoicePayments = candidateAdvancePayment.getInvoicePaymentList();
    if (invoicePayments == null) {
      return false;
    }
    BigDecimal totalAmount =
        invoicePayments.stream()
            .map(InvoicePayment::getAmount)
            .reduce(BigDecimal::add)
            .orElse(BigDecimal.ZERO);
    return totalAmount.compareTo(invoiceTotal) > 0;
  }

  protected boolean removeBecauseOfAmountRemaining(Invoice invoice, Invoice candidateAdvancePayment)
      throws AxelorException {
    List<InvoicePayment> invoicePayments = candidateAdvancePayment.getInvoicePaymentList();
    // no payment : remove the candidate invoice
    if (invoicePayments == null || invoicePayments.isEmpty()) {
      return true;
    }

    // if there is no move generated, we simply check if the payment was
    // imputed
    if (!accountConfigService
        .getAccountConfig(invoice.getCompany())
        .getGenerateMoveForInvoicePayment()) {
      for (InvoicePayment invoicePayment : invoicePayments) {
        if (invoicePayment.getImputedBy() == null) {
          return false;
        }
      }
      return true;
    }

    // else we check the remaining amount
    for (InvoicePayment invoicePayment : invoicePayments) {
      Move move = invoicePayment.getMove();
      if (move == null) {
        continue;
      }
      List<MoveLine> moveLineList = move.getMoveLineList();
      if (moveLineList == null || moveLineList.isEmpty()) {
        continue;
      }
      for (MoveLine moveLine : moveLineList) {
        Account account = moveLine.getAccount();
        if (account == null || !account.getUseForPartnerBalance()) {
          continue;
        }
        BigDecimal amountRemaining = moveLine.getAmountRemaining();
        if (amountRemaining != null && amountRemaining.abs().compareTo(BigDecimal.ZERO) > 0) {
          return false;
        }
      }
    }
    return true;
  }

  @Override
  public List<MoveLine> getMoveLinesFromAdvancePayments(Invoice invoice) throws AxelorException {
    if (appAccountService.getAppAccount().getManageAdvancePaymentInvoice()) {
      return getMoveLinesFromInvoiceAdvancePayments(invoice);
    } else {
      return getMoveLinesFromSOAdvancePayments(invoice);
    }
  }

  @Override
  public List<MoveLine> getMoveLinesFromInvoiceAdvancePayments(Invoice invoice)
      throws AxelorException {
    List<MoveLine> advancePaymentMoveLines = new ArrayList<>();

    Set<Invoice> advancePayments = invoice.getAdvancePaymentInvoiceSet();
    List<InvoicePayment> invoicePayments;
    if (advancePayments == null || advancePayments.isEmpty()) {
      return advancePaymentMoveLines;
    }
    InvoicePaymentToolService invoicePaymentToolService =
        Beans.get(InvoicePaymentToolService.class);
    for (Invoice advancePayment : advancePayments) {
      invoicePayments = advancePayment.getInvoicePaymentList();
      // Since purchase order can have advance payment we check if it is a purchase or not
      // If it is a purchase, we must add debit lines from payment and not credit line.
      if (moveToolService.isDebitCustomer(invoice, true)) {
        List<MoveLine> creditMoveLines =
            invoicePaymentToolService.getMoveLinesFromPayments(invoicePayments, true);
        advancePaymentMoveLines.addAll(creditMoveLines);
      } else {
        List<MoveLine> debitMoveLines =
            invoicePaymentToolService.getMoveLinesFromPayments(invoicePayments, false);
        advancePaymentMoveLines.addAll(debitMoveLines);
      }
    }
    return advancePaymentMoveLines;
  }

  @Override
  public List<MoveLine> getMoveLinesFromSOAdvancePayments(Invoice invoice) {
    return new ArrayList<>();
  }

  protected String writeGeneralFilterForAdvancePayment() {
    return "self.statusSelect = :_status AND self.operationSubTypeSelect = :_operationSubType AND self.operationTypeSelect = :_operationType";
  }

  @Override
  public BankDetails getBankDetails(Invoice invoice) throws AxelorException {
    BankDetails bankDetails;

    if (invoice.getSchedulePaymentOk() && invoice.getPaymentSchedule() != null) {
      bankDetails = invoice.getPaymentSchedule().getBankDetails();
      if (bankDetails != null) {
        return bankDetails;
      }
    }

    bankDetails = invoice.getBankDetails();

    if (bankDetails != null) {
      return bankDetails;
    }

    Partner partner = invoice.getPartner();
    Preconditions.checkNotNull(partner);
    bankDetails = Beans.get(BankDetailsRepository.class).findDefaultByPartner(partner);

    if (bankDetails != null) {
      return bankDetails;
    }

    throw new AxelorException(
        invoice,
        TraceBackRepository.CATEGORY_MISSING_FIELD,
        I18n.get(AccountExceptionMessage.PARTNER_BANK_DETAILS_MISSING),
        partner.getName());
  }

  @Override
  public int getPurchaseTypeOrSaleType(Invoice invoice) {
    if (invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_CLIENT_SALE
        || invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_CLIENT_REFUND) {
      return PriceListRepository.TYPE_SALE;
    } else if (invoice.getOperationTypeSelect()
            == InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE
        || invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_SUPPLIER_REFUND) {
      return PriceListRepository.TYPE_PURCHASE;
    }
    return -1;
  }

  @Override
  public Pair<Integer, Integer> massValidate(Collection<? extends Number> invoiceIds) {
    return massProcess(invoiceIds, this::validate, STATUS_DRAFT);
  }

  @Override
  public Pair<Integer, Integer> massValidateAndVentilate(Collection<? extends Number> invoiceIds) {
    return massProcess(invoiceIds, this::validateAndVentilate, STATUS_DRAFT);
  }

  @Override
  public Pair<Integer, Integer> massVentilate(Collection<? extends Number> invoiceIds) {
    return massProcess(invoiceIds, this::ventilate, STATUS_VALIDATED);
  }

  private Pair<Integer, Integer> massProcess(
      Collection<? extends Number> invoiceIds,
      ThrowConsumer<Invoice, Exception> consumer,
      int statusSelect) {
    IntCounter doneCounter = new IntCounter();

    int errorCount =
        ModelHelper.apply(
            Invoice.class,
            invoiceIds,
            new ThrowConsumer<Invoice, Exception>() {
              @Override
              public void accept(Invoice invoice) throws Exception {
                if (invoice.getStatusSelect() == statusSelect) {
                  try {
                    consumer.accept(invoice);
                    doneCounter.increment();
                  } catch (Exception e) {
                    TraceBackService.trace(e);
                    throw e;
                  }
                }
              }
            });

    return Pair.of(doneCounter.intValue(), errorCount);
  }

  private static class IntCounter extends Number {
    private static final long serialVersionUID = -5434353935712805399L;
    private int count = 0;

    public void increment() {
      ++count;
    }

    @Override
    public int intValue() {
      return count;
    }

    @Override
    public long longValue() {
      return Long.valueOf(count);
    }

    @Override
    public float floatValue() {
      return Float.valueOf(count);
    }

    @Override
    public double doubleValue() {
      return Double.valueOf(count);
    }
  }

  @Override
  public Boolean checkPartnerBankDetailsList(Invoice invoice) {
    PaymentMode paymentMode = invoice.getPaymentMode();
    Partner partner = invoice.getPartner();

    if (partner == null || paymentMode == null) {
      return true;
    }

    int paymentModeInOutSelect = paymentMode.getInOutSelect();
    int paymentModeTypeSelect = paymentMode.getTypeSelect();

    if ((paymentModeInOutSelect == PaymentModeRepository.IN
            && (paymentModeTypeSelect == PaymentModeRepository.TYPE_IPO
                || paymentModeTypeSelect == PaymentModeRepository.TYPE_IPO_CHEQUE
                || paymentModeTypeSelect == PaymentModeRepository.TYPE_DD))
        || (paymentModeInOutSelect == PaymentModeRepository.OUT
            && paymentModeTypeSelect == PaymentModeRepository.TYPE_TRANSFER)) {
      return partner.getBankDetailsList().stream().anyMatch(bankDetails -> bankDetails.getActive());
    }

    return true;
  }

  @Override
  @Transactional
  public void refusalToPay(
      Invoice invoice, CancelReason reasonOfRefusalToPay, String reasonOfRefusalToPayStr) {

    User currentUser = AuthUtils.getUser();
    for (InvoiceTerm invoiceTerm : invoice.getInvoiceTermList()) {
      invoiceTermPfpService.refusalToPay(
          invoiceTerm, reasonOfRefusalToPay, reasonOfRefusalToPayStr);
    }
    invoice.setPfpValidatorUser(currentUser);
    invoice.setPfpValidateStatusSelect(InvoiceRepository.PFP_STATUS_LITIGATION);
    invoice.setDecisionPfpTakenDateTime(
        appBaseService.getTodayDateTime(invoice.getCompany()).toLocalDateTime());
    invoice.setReasonOfRefusalToPay(reasonOfRefusalToPay);
    invoice.setReasonOfRefusalToPayStr(
        reasonOfRefusalToPayStr != null ? reasonOfRefusalToPayStr : reasonOfRefusalToPay.getName());

    invoiceRepo.save(invoice);
  }

  protected boolean checkEnablePDFGenerationOnVentilation(Invoice invoice) throws AxelorException {
    // isPurchase() = isSupplier()
    if (appAccountService.getAppInvoice().getAutoGenerateInvoicePrintingFileOnSaleInvoice()
        && !InvoiceToolService.isPurchase(invoice)) {
      return true;
    }
    if (appAccountService.getAppInvoice().getAutoGenerateInvoicePrintingFileOnPurchaseInvoice()
        && InvoiceToolService.isPurchase(invoice)) {
      return true;
    }
    return false;
  }

  @Override
  public String checkNotLetteredAdvancePaymentMoveLines(Invoice invoice) throws AxelorException {
    if (invoice.getOperationTypeSelect() == InvoiceRepository.OPERATION_TYPE_SUPPLIER_PURCHASE) {
      long supplierNotLetteredAdvancePaymentMoveLinesAmount =
          getNotLetteredAdvancePaymentMoveLinesAmount(invoice.getPartner());

      if (supplierNotLetteredAdvancePaymentMoveLinesAmount > 0) {
        return I18n.get(AccountExceptionMessage.INVOICE_NOT_LETTERED_SUPPLIER_ADVANCE_MOVE_LINES);
      }
    }
    return null;
  }

  protected long getNotLetteredAdvancePaymentMoveLinesAmount(Partner partner) {
    return JPA.em()
        .createQuery(
            "Select moveLine.id "
                + "FROM  MoveLine moveLine "
                + "LEFT JOIN Move move on moveLine.move.id = move.id "
                + "LEFT JOIN Invoice invoice on move.id = invoice.move.id "
                + "LEFT JOIN Account account on moveLine.account.id = account.id "
                + "LEFT JOIN AccountType accountType on account.accountType.id = accountType.id "
                + "LEFT JOIN Partner partner on moveLine.partner.id = partner.id "
                + "WHERE invoice.move = null "
                + "AND moveLine.debit > 0 "
                + "AND moveLine.amountRemaining > 0 "
                + "AND accountType.technicalTypeSelect = ?1 "
                + "AND move.statusSelect in (?2,?3) "
                + "AND partner.id = ?4")
        .setParameter(1, AccountTypeRepository.TYPE_PAYABLE)
        .setParameter(2, MoveRepository.STATUS_DAYBOOK)
        .setParameter(3, MoveRepository.STATUS_ACCOUNTED)
        .setParameter(4, partner.getId())
        .getResultList()
        .size();
  }

  @Override
  public boolean checkInvoiceLinesAnalyticDistribution(Invoice invoice) {
    return CollectionUtils.isEmpty(invoice.getInvoiceLineList())
        || invoice.getInvoiceLineList().stream()
            .allMatch(invoiceLineService::checkAnalyticDistribution);
  }

  @Override
  public boolean checkInvoiceLinesCutOffDates(Invoice invoice) {
    return invoice.getInvoiceLineList() == null
        || invoice.getInvoiceLineList().stream().allMatch(invoiceLineService::checkCutOffDates);
  }

  @Override
  public boolean checkManageCutOffDates(Invoice invoice) {
    return CollectionUtils.isNotEmpty(invoice.getInvoiceLineList())
        && invoice.getInvoiceLineList().stream()
            .anyMatch(invoiceLine -> invoiceLineService.checkManageCutOffDates(invoiceLine));
  }

  @Override
  public void applyCutOffDates(Invoice invoice) {
    if (CollectionUtils.isNotEmpty(invoice.getInvoiceLineList())) {
      invoice
          .getInvoiceLineList()
          .forEach(invoiceLine -> invoiceLineService.applyCutOffDates(invoiceLine, invoice));
    }
  }

  @Override
  public boolean isSelectedPfpValidatorEqualsPartnerPfpValidator(Invoice invoice) {
    return invoice.getPfpValidatorUser() != null
        && invoice
            .getPfpValidatorUser()
            .equals(
                invoiceTermPfpToolService.getPfpValidatorUser(
                    invoice.getPartner(), invoice.getCompany()));
  }

  @Override
  public void updateUnpaidInvoiceTerms(Invoice invoice) {
    invoice.getInvoiceTermList().stream()
        .filter(it -> !it.getIsPaid() && it.getAmount().equals(it.getAmountRemaining()))
        .forEach(it -> this.updateUnpaidInvoiceTerm(invoice, it));
  }

  protected void updateUnpaidInvoiceTerm(Invoice invoice, InvoiceTerm invoiceTerm) {
    if (invoiceTerm.getPaymentMode() == null) {
      invoiceTerm.setPaymentMode(invoice.getPaymentMode());
    }
    if (invoiceTerm.getBankDetails() == null) {
      invoiceTerm.setBankDetails(invoice.getBankDetails());
    }
  }

  @Override
  public boolean checkInvoiceTerms(Invoice invoice) throws AxelorException {
    return CollectionUtils.isNotEmpty(invoiceTermFilterService.getUnpaidInvoiceTerms(invoice));
  }

  @Override
  public LocalDate getFinancialDiscountDeadlineDate(
      Invoice invoice, FinancialDiscount financialDiscount) {
    if (invoice.getInvoiceDate() == null) {
      return null;
    }

    int discountDelay =
        Optional.ofNullable(financialDiscount).map(FinancialDiscount::getDiscountDelay).orElse(0);

    LocalDate deadlineDate = invoice.getDueDate().minusDays(discountDelay);

    return deadlineDate.isBefore(invoice.getInvoiceDate())
        ? invoice.getInvoiceDate()
        : deadlineDate;
  }

  public void updateInvoiceTermsParentFields(Invoice invoice) {
    List<InvoiceTerm> invoiceTermList = invoice.getInvoiceTermList();
    if (CollectionUtils.isEmpty(invoiceTermList)) {
      return;
    }
    invoiceTermList.forEach(
        it ->
            invoiceTermService.setParentFields(
                it,
                Optional.ofNullable(it.getMoveLine()).map(MoveLine::getMove).orElse(null),
                it.getMoveLine(),
                invoice));
  }

  @Override
  public Invoice computeEstimatedPaymentDate(Invoice invoice) {
    if (CollectionUtils.isEmpty(invoice.getInvoiceTermList())) {
      return invoice;
    }
    if (invoice.getPartner() != null && invoice.getPartner().getPaymentDelay() != null) {

      int paymentDelay = invoice.getPartner().getPaymentDelay().intValue();

      for (InvoiceTerm invoiceTerm : invoice.getInvoiceTermList()) {
        if (invoiceTerm.getDueDate() != null && invoiceTerm.getEstimatedPaymentDate() == null) {
          invoiceTerm.setEstimatedPaymentDate(invoiceTerm.getDueDate().plusDays(paymentDelay));
        }
      }
    } else {
      for (InvoiceTerm invoiceTerm : invoice.getInvoiceTermList()) {
        if (invoiceTerm.getEstimatedPaymentDate() != null) {
          continue;
        }

        LocalDate estimatedPaymentDate = invoiceTerm.getDueDate();

        invoiceTerm.setEstimatedPaymentDate(estimatedPaymentDate);
      }
    }
    return invoice;
  }

  @Override
  public void updateThirdPartyPayerPartner(Invoice invoice) {
    if (CollectionUtils.isNotEmpty(invoice.getInvoiceTermList())) {
      invoice.getInvoiceTermList().stream()
          .filter(it -> it.getAmount().compareTo(it.getAmountRemaining()) == 0)
          .forEach(it -> it.setThirdPartyPayerPartner(invoice.getThirdPartyPayerPartner()));
    }
  }

  @Override
  public FiscalPosition manageFiscalPositionFromCompanyTaxNumber(Invoice invoice) {
    FiscalPosition fiscalPosition = invoice.getFiscalPosition();
    TaxNumber companyTaxNumber = invoice.getCompanyTaxNumber();

    if (companyTaxNumber != null) {
      Set<FiscalPosition> fiscalPositionSet = companyTaxNumber.getFiscalPositionSet();
      fiscalPosition = (fiscalPositionSet.size() == 1) ? fiscalPositionSet.iterator().next() : null;
    }

    return fiscalPosition;
  }

  @Override
  public TaxNumber getDefaultCompanyTaxNumber(Invoice invoice) {
    TaxNumber taxNumber = null;
    Company company = invoice.getCompany();

    if (company != null) {
      Partner partner = company.getPartner();
      if (partner != null) {
        String partnerTaxNumber = partner.getTaxNbr();
        if (StringUtils.notEmpty(partnerTaxNumber)) {
          taxNumber =
              company.getTaxNumberList().stream()
                  .filter(taxNb -> partnerTaxNumber.equals(taxNb.getTaxNbr()))
                  .findFirst()
                  .orElse(null);
        }
      }
    }
    return taxNumber;
  }
}
