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
package com.axelor.apps.stock.service;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.AxelorMessageException;
import com.axelor.apps.base.db.Address;
import com.axelor.apps.base.db.CancelReason;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.Unit;
import com.axelor.apps.base.db.repo.CompanyRepository;
import com.axelor.apps.base.db.repo.ProductRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.MapGoogleService;
import com.axelor.apps.base.service.MapOsmService;
import com.axelor.apps.base.service.ProductCompanyService;
import com.axelor.apps.base.service.TradingNameService;
import com.axelor.apps.base.service.UnitConversionService;
import com.axelor.apps.base.service.administration.SequenceService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.apps.stock.db.FreightCarrierMode;
import com.axelor.apps.stock.db.Incoterm;
import com.axelor.apps.stock.db.InventoryLine;
import com.axelor.apps.stock.db.LogisticalForm;
import com.axelor.apps.stock.db.MassStockMove;
import com.axelor.apps.stock.db.ShipmentMode;
import com.axelor.apps.stock.db.StockConfig;
import com.axelor.apps.stock.db.StockLocation;
import com.axelor.apps.stock.db.StockMove;
import com.axelor.apps.stock.db.StockMoveLine;
import com.axelor.apps.stock.db.TrackingNumber;
import com.axelor.apps.stock.db.TrackingNumberConfiguration;
import com.axelor.apps.stock.db.repo.InventoryLineRepository;
import com.axelor.apps.stock.db.repo.StockLocationRepository;
import com.axelor.apps.stock.db.repo.StockMoveLineRepository;
import com.axelor.apps.stock.db.repo.StockMoveRepository;
import com.axelor.apps.stock.exception.StockExceptionMessage;
import com.axelor.apps.stock.service.app.AppStockService;
import com.axelor.apps.stock.service.config.StockConfigService;
import com.axelor.apps.stock.utils.BatchProcessorHelper;
import com.axelor.apps.stock.utils.JpaModelHelper;
import com.axelor.common.ObjectUtils;
import com.axelor.db.JPA;
import com.axelor.db.Query;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.message.db.Template;
import com.axelor.message.service.TemplateMessageService;
import com.axelor.studio.db.repo.AppBaseRepository;
import com.google.common.base.MoreObjects;
import com.google.common.base.Strings;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.lang.invoke.MethodHandles;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StockMoveServiceImpl implements StockMoveService {

  private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  protected StockMoveLineService stockMoveLineService;
  protected AppBaseService appBaseService;
  protected StockMoveRepository stockMoveRepo;
  protected PartnerProductQualityRatingService partnerProductQualityRatingService;
  protected ProductRepository productRepository;
  protected StockMoveToolService stockMoveToolService;
  protected StockMoveLineRepository stockMoveLineRepo;
  protected PartnerStockSettingsService partnerStockSettingsService;
  protected StockConfigService stockConfigService;
  protected AppStockService appStockService;
  protected ProductCompanyService productCompanyService;
  protected StockLocationService stockLocationService;
  protected WeightedAveragePriceService weightedAveragePriceService;

  @Inject
  public StockMoveServiceImpl(
      StockMoveLineService stockMoveLineService,
      StockMoveToolService stockMoveToolService,
      StockMoveLineRepository stockMoveLineRepository,
      AppBaseService appBaseService,
      StockMoveRepository stockMoveRepository,
      PartnerProductQualityRatingService partnerProductQualityRatingService,
      ProductRepository productRepository,
      PartnerStockSettingsService partnerStockSettingsService,
      StockConfigService stockConfigService,
      AppStockService appStockService,
      ProductCompanyService productCompanyService,
      StockLocationService stockLocationService,
      WeightedAveragePriceService weightedAveragePriceService) {
    this.stockMoveLineService = stockMoveLineService;
    this.stockMoveToolService = stockMoveToolService;
    this.stockMoveLineRepo = stockMoveLineRepository;
    this.appBaseService = appBaseService;
    this.stockMoveRepo = stockMoveRepository;
    this.partnerProductQualityRatingService = partnerProductQualityRatingService;
    this.productRepository = productRepository;
    this.partnerStockSettingsService = partnerStockSettingsService;
    this.stockConfigService = stockConfigService;
    this.appStockService = appStockService;
    this.productCompanyService = productCompanyService;
    this.stockLocationService = stockLocationService;
    this.weightedAveragePriceService = weightedAveragePriceService;
  }

  /**
   * Generic method to create any stock move
   *
   * @param fromAddress
   * @param toAddress
   * @param company
   * @param clientPartner
   * @param fromStockLocation
   * @param toStockLocation
   * @param realDate
   * @param estimatedDate
   * @param note
   * @param shipmentMode
   * @param freightCarrierMode
   * @param carrierPartner
   * @param forwarderPartner
   * @param incoterm
   * @return
   * @throws AxelorException No Stock move sequence defined
   */
  @Override
  public StockMove createStockMove(
      Address fromAddress,
      Address toAddress,
      Company company,
      Partner clientPartner,
      StockLocation fromStockLocation,
      StockLocation toStockLocation,
      LocalDate realDate,
      LocalDate estimatedDate,
      String note,
      ShipmentMode shipmentMode,
      FreightCarrierMode freightCarrierMode,
      Partner carrierPartner,
      Partner forwarderPartner,
      Incoterm incoterm,
      int typeSelect)
      throws AxelorException {

    StockMove stockMove =
        this.createStockMove(
            fromAddress,
            toAddress,
            company,
            fromStockLocation,
            toStockLocation,
            realDate,
            estimatedDate,
            note,
            typeSelect);
    stockMove.setPartner(clientPartner);
    stockMove.setShipmentMode(shipmentMode);
    stockMove.setFreightCarrierMode(freightCarrierMode);
    stockMove.setCarrierPartner(carrierPartner);
    stockMove.setForwarderPartner(forwarderPartner);
    if (appStockService.getAppStock().getIsIncotermEnabled()) {
      stockMove.setIncoterm(incoterm);
    }
    stockMove.setNote(note);
    stockMove.setIsIspmRequired(stockMoveToolService.getDefaultISPM(clientPartner, toAddress));

    return stockMove;
  }

  /**
   * Generic method to create any stock move for internal stock move (without partner information)
   *
   * @param fromAddress
   * @param toAddress
   * @param company
   * @param fromStockLocation
   * @param toStockLocation
   * @param realDate
   * @param estimatedDate
   * @param note
   * @param typeSelect
   * @return
   * @throws AxelorException No Stock move sequence defined
   */
  @Override
  public StockMove createStockMove(
      Address fromAddress,
      Address toAddress,
      Company company,
      StockLocation fromStockLocation,
      StockLocation toStockLocation,
      LocalDate realDate,
      LocalDate estimatedDate,
      String note,
      int typeSelect)
      throws AxelorException {

    StockMove stockMove = new StockMove();

    if (stockMove.getStockMoveLineList() == null) {
      stockMove.setStockMoveLineList(new ArrayList<>());
    }

    stockMove.setFromAddress(fromAddress);
    stockMove.setToAddress(toAddress);
    stockMoveToolService.computeAddressStr(stockMove);
    stockMove.setCompany(company);
    stockMove.setStatusSelect(StockMoveRepository.STATUS_DRAFT);
    stockMove.setRealDate(realDate);
    stockMove.setEstimatedDate(estimatedDate);
    stockMove.setFromStockLocation(fromStockLocation);
    stockMove.setToStockLocation(toStockLocation);
    stockMove.setNote(note);
    stockMove.setPrintingSettings(
        Beans.get(TradingNameService.class).getDefaultPrintingSettings(null, company));

    stockMove.setTypeSelect(typeSelect);
    stockMove.setIsWithBackorder(company.getStockConfig().getIsWithBackorder());
    if (typeSelect == StockMoveRepository.TYPE_INCOMING) {
      stockMove.setIsWithReturnSurplus(company.getStockConfig().getIsWithReturnSurplus());
    }
    return stockMove;
  }

  @Override
  public StockMove createStockMove(
      Address fromAddress,
      Address toAddress,
      Company company,
      StockLocation fromStockLocation,
      StockLocation toStockLocation,
      LocalDate realDate,
      LocalDate estimatedDate,
      int typeSelect,
      MassStockMove massStockMove)
      throws AxelorException {
    StockMove stockMove =
        createStockMove(
            fromAddress,
            toAddress,
            company,
            fromStockLocation,
            toStockLocation,
            realDate,
            estimatedDate,
            null,
            StockMoveRepository.TYPE_INTERNAL);
    stockMove.setMassStockMove(massStockMove);

    return stockMove;
  }

  @Override
  public StockMove createStockMoveMobility(
      StockLocation fromStockLocation,
      StockLocation toStockLocation,
      Company company,
      List<StockMoveLine> stockMoveLines)
      throws AxelorException {

    StockMove stockMove = createStockMoveMobility(fromStockLocation, toStockLocation, company);
    this.plan(stockMove);
    if (stockMoveLines != null) {
      for (StockMoveLine stockMoveLine : stockMoveLines) {
        // This method will already set sml.stockMove = stockMove so no need to add in list.
        createStockMoveLine(stockMove, stockMoveLine);
      }
    }

    return stockMove;
  }

  @Transactional(rollbackOn = {Exception.class})
  protected StockMove createStockMoveMobility(
      StockLocation fromStockLocation, StockLocation toStockLocation, Company company) {
    StockMove stockMove = new StockMove();
    stockMove.setStatusSelect(StockMoveRepository.STATUS_DRAFT);
    stockMove.setTypeSelect(StockMoveRepository.TYPE_INTERNAL);
    stockMove.setCompany(company);
    stockMove.setFromStockLocation(fromStockLocation);
    stockMove.setFromAddress(fromStockLocation.getAddress());
    stockMove.setTradingName(fromStockLocation.getTradingName());
    stockMove.setToStockLocation(toStockLocation);
    stockMove.setToAddress(toStockLocation.getAddress());
    stockMove.setNote(""); // comment to display on stock move
    stockMove.setPickingOrderComments(""); // comment to display on picking order
    stockMove.setRealDate(LocalDate.now());
    stockMove.setEstimatedDate(LocalDate.now());
    return stockMoveRepo.save(stockMove);
  }

  /**
   * Usage mostly for mobile aos
   *
   * @param stockMove
   * @param stockMoveLine
   * @throws AxelorException
   */
  @Transactional(rollbackOn = {Exception.class})
  protected StockMoveLine createStockMoveLine(StockMove stockMove, StockMoveLine stockMoveLine)
      throws AxelorException {

    Product product = stockMoveLine.getProduct();
    stockMoveLineService.setProductInfo(stockMove, stockMoveLine, stockMove.getCompany());

    TrackingNumberConfiguration trackingNumberConfiguration =
        (TrackingNumberConfiguration)
            productCompanyService.get(
                product, "trackingNumberConfiguration", stockMove.getCompany());
    if (trackingNumberConfiguration != null) {
      stockMoveLine.setTrackingNumber(stockMoveLine.getTrackingNumber());
    }

    if (stockMoveLine.getToStockLocation() == null) {
      stockMoveLine.setToStockLocation(stockMove.getToStockLocation());
    }

    if (stockMoveLine.getFromStockLocation() == null) {
      stockMoveLine.setFromStockLocation(stockMove.getFromStockLocation());
    }

    stockMoveLine.setIsRealQtyModifiedByUser(true);
    stockMoveLine.setUnitPriceUntaxed(product.getLastPurchasePrice());
    stockMove.addStockMoveLineListItem(stockMoveLine);
    stockMoveLineRepo.save(stockMoveLine);
    stockMoveLineService.setAvailableStatus(stockMoveLine, stockMove);
    stockMoveLineService.compute(stockMoveLine, stockMove);
    return stockMoveLineRepo.save(stockMoveLine);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void validate(StockMove stockMove) throws AxelorException {

    this.plan(stockMove);
    this.realize(stockMove);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void goBackToDraft(StockMove stockMove) throws AxelorException {
    if (stockMove.getStatusSelect() != StockMoveRepository.STATUS_CANCELED) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_CANNOT_GO_BACK_TO_DRAFT));
    }
    stockMove.setAvailabilityRequest(false);
    stockMove.setPickingEditDate(null);
    stockMove.setPickingIsEdited(false);
    stockMove.setStatusSelect(StockMoveRepository.STATUS_DRAFT);
  }

  @Override
  public void plan(StockMove stockMove) throws AxelorException {
    planStockMove(stockMove, true);
    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING
        && stockMove.getPlannedStockMoveAutomaticMail() != null
        && stockMove.getPlannedStockMoveAutomaticMail()) {
      sendMailForStockMove(stockMove, stockMove.getPlannedStockMoveMessageTemplate());
    }
  }

  @Override
  public void planWithNoSplit(StockMove stockMove) throws AxelorException {
    planStockMove(stockMove, false);
    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING
        && stockMove.getPlannedStockMoveAutomaticMail() != null
        && stockMove.getPlannedStockMoveAutomaticMail()) {
      sendMailForStockMove(stockMove, stockMove.getPlannedStockMoveMessageTemplate());
    }
  }

  @Transactional(rollbackOn = {Exception.class})
  protected void planStockMove(StockMove stockMove, boolean splitByTrackingNumber)
      throws AxelorException {
    if (stockMove.getStatusSelect() == null
        || stockMove.getStatusSelect() != StockMoveRepository.STATUS_DRAFT) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_PLAN_WRONG_STATUS));
    }

    stockMove = cancelBackorderOnPlan(stockMove);

    LOG.debug("Stock move planification : {} ", stockMove.getStockMoveSeq());

    // This call will split move line by tracking number
    // But only works if the line has not been already splited
    if (splitByTrackingNumber) {
      stockMoveLineService.splitStockMoveLineByTrackingNumber(stockMove);
    }

    stockMove = JpaModelHelper.ensureManaged(stockMove);
    String draftSeq;

    // Set the sequence.
    if (Beans.get(SequenceService.class)
        .isEmptyOrDraftSequenceNumber(stockMove.getStockMoveSeq())) {
      draftSeq = stockMove.getStockMoveSeq();
      stockMove.setStockMoveSeq(
          stockMoveToolService.getSequenceStockMove(
              stockMove.getTypeSelect(), stockMove.getCompany(), stockMove));
    } else {
      draftSeq = null;
    }

    if (Strings.isNullOrEmpty(stockMove.getName())
        || draftSeq != null && stockMove.getName().startsWith(draftSeq)) {
      stockMove.setName(stockMoveToolService.computeName(stockMove));
    }

    int initialStatus = stockMove.getStatusSelect();

    setPlannedStatus(stockMove);

    updateLocations(stockMove, initialStatus);
    stockMove = JpaModelHelper.ensureManaged(stockMove);
    stockMove.setCancelReason(null);
    stockMove.setRealDate(null);

    stockMove.setExTaxTotal(stockMoveToolService.compute(stockMove));

    stockMoveRepo.save(stockMove);
  }

  @Override
  public Optional<StockMove> getBackorder(StockMove stockMove) {
    Long backorderId = stockMove.getBackorderId();
    if (backorderId == null || backorderId == 0) {
      return Optional.empty();
    }
    return Optional.ofNullable(stockMoveRepo.find(backorderId))
        .filter(backorder -> stockMove.equals(backorder.getStockMoveOrigin()));
  }

  protected StockMove cancelBackorderOnPlan(StockMove stockMove) throws AxelorException {
    Long backorderId = stockMove.getBackorderId();
    if (backorderId == null || backorderId == 0) {
      return stockMove;
    }
    Optional<StockMove> backorder = getBackorder(stockMove);
    if (backorder.isPresent()
        && backorder.get().getStatusSelect() == StockMoveRepository.STATUS_REALIZED) {
      return stockMove;
    }
    CancelReason cancelReason = stockMove.getCancelReason();
    stockMove.setBackorderId(null);
    stockMoveRepo.save(stockMove);
    if (backorder.isEmpty()) {
      return stockMove;
    }
    StockMove backorderStockMove = backorder.get();
    if (backorderStockMove.getStatusSelect() == StockMoveRepository.STATUS_DRAFT) {
      if (cancelReason != null) {
        applyCancelReason(backorderStockMove, cancelReason);
      }
      setCancelStatus(backorderStockMove);
    } else if (backorderStockMove.getStatusSelect() == StockMoveRepository.STATUS_PLANNED) {
      if (cancelReason != null) {
        cancel(backorderStockMove, cancelReason);
      } else {
        cancel(backorderStockMove);
      }
    }
    return JpaModelHelper.ensureManaged(stockMove);
  }

  /**
   * Change status select to planned, then save.
   *
   * @param stockMove the stock move to be modified.
   */
  protected void setPlannedStatus(StockMove stockMove) {
    stockMove.setStatusSelect(StockMoveRepository.STATUS_PLANNED);
    stockMoveRepo.save(stockMove);
  }

  /**
   * Update locations from a planned stock move, by copying stock move lines in the stock move then
   * updating locations.
   *
   * @param stockMove
   * @param initialStatus the initial status of the stock move.
   * @throws AxelorException
   */
  @Override
  public void updateLocations(StockMove stockMove, int initialStatus) throws AxelorException {

    copyPlannedStockMoveLines(stockMove);
    final Set<Long> plannedLineIds = getPlannedStockMoveLineIds(stockMove, true);
    stockMoveLineService.updateLocations(
        initialStatus,
        StockMoveRepository.STATUS_PLANNED,
        plannedLineIds,
        stockMove.getEstimatedDate(),
        false,
        true,
        true);
  }

  protected void copyPlannedStockMoveLines(StockMove stockMove) {
    clearPlannedStockMoveLine(stockMove, true);

    final long stockMoveId = stockMove.getId();
    Query<StockMoveLine> query = getStockMoveLineQuery(stockMoveId);
    final StockMove[] stockMoveHolder = {stockMoveRepo.find(stockMoveId)};
    BatchProcessorHelper.of()
        .<StockMoveLine>forEachByQuery(
            query,
            line -> {
              StockMoveLine copy = stockMoveLineRepo.copy(line, false);
              copy.setArchived(true);
              copy.setPlannedStockMove(stockMoveHolder[0]);
              stockMoveLineRepo.save(copy);
            },
            () -> stockMoveHolder[0] = stockMoveRepo.find(stockMoveId));
  }

  protected void clearPlannedStockMoveLine(StockMove stockMove, boolean clearOnEachBatch) {
    final long stockMoveId = stockMove.getId();
    final StockMove[] stockMoveHolder = {stockMoveRepo.find(stockMoveId)};
    int clearOnBatch = clearOnEachBatch ? 1 : 0;
    Query<StockMoveLine> plannedStockMoveLineQuery = getPlannedStockMoveLineQuery(stockMoveId);
    BatchProcessorHelper.builder()
        .clearEveryNBatch(clearOnBatch)
        .build()
        .<StockMoveLine>forEachByQuery(
            plannedStockMoveLineQuery,
            stockMoveLineRepo::remove,
            () -> stockMoveHolder[0] = stockMoveRepo.find(stockMoveId));
  }

  @Override
  public String realize(StockMove stockMove) throws AxelorException {
    return realize(stockMove, true);
  }

  @Override
  public String realize(StockMove stockMove, boolean checkOngoingInventoryFlag)
      throws AxelorException {
    String newStockSeq = realizeStockMove(stockMove, checkOngoingInventoryFlag);

    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING
        && stockMove.getRealStockMoveAutomaticMail() != null
        && stockMove.getRealStockMoveAutomaticMail()) {
      sendMailForStockMove(stockMove, stockMove.getRealStockMoveMessageTemplate());
    }

    return newStockSeq;
  }

  @Transactional(rollbackOn = {Exception.class})
  protected String realizeStockMove(StockMove stockMove, boolean checkOngoingInventoryFlag)
      throws AxelorException {
    if (stockMove.getStatusSelect() == null
        || stockMove.getStatusSelect() != StockMoveRepository.STATUS_PLANNED) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_REALIZATION_WRONG_STATUS));
    }

    LOG.debug("Stock realization : {} ", stockMove.getStockMoveSeq());

    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_INCOMING
        && !stockMove.getIsReversion()
        && appStockService.getAppStock().getIsRequiredShipmentSupplierDetails()
        && (stockMove.getSupplierShipmentDate() == null
            || Strings.isNullOrEmpty(stockMove.getSupplierShipmentRef()))) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(StockExceptionMessage.STOCK_MOVE_MISSING_SUPPLIER_SHIPMENT_DETAILS));
    }

    checkSupplierDeliveryDate(stockMove);

    if (checkOngoingInventoryFlag) {
      checkOngoingInventory(stockMove);
    }

    int initialStatus = stockMove.getStatusSelect();

    String newStockSeq = null;
    stockMoveLineService.checkTrackingNumber(stockMove);
    stockMoveLineService.checkConformitySelection(stockMove);
    fillRealizeWapPriceForStockMove(stockMove);

    stockMoveLineService.checkExpirationDates(stockMove);

    BigDecimal exTaxTotal = stockMoveToolService.compute(stockMove);
    stockMove = JpaModelHelper.ensureManaged(stockMove);
    setRealizedStatus(stockMove);
    stockMove.setRealDate(appBaseService.getTodayDate(stockMove.getCompany()));
    stockMove.setExTaxTotal(exTaxTotal);

    stockMove = stockMoveRepo.save(stockMove);

    stockMoveLineService.updateLocations(
        initialStatus,
        StockMoveRepository.STATUS_CANCELED,
        getPlannedStockMoveLineIds(stockMove, true),
        stockMove.getEstimatedDate(),
        false,
        false,
        true);

    stockMoveLineService.updateLocations(
        StockMoveRepository.STATUS_DRAFT,
        StockMoveRepository.STATUS_REALIZED,
        getStockMoveLineIds(stockMove),
        stockMove.getEstimatedDate(),
        true,
        true,
        true);

    stockMove = JpaModelHelper.ensureManaged(stockMove);
    clearPlannedStockMoveLine(stockMove, true);
    storeCustomsCodesForStockMove(stockMove);
    resetMasses(stockMove);

    boolean mustBeSplit = mustBeSplit(stockMove);
    if (stockMove.getIsWithBackorder() && mustBeSplit) {
      Optional<StockMove> newStockMove =
          copyAndSplitStockMove(JpaModelHelper.ensureManaged(stockMove));
      if (newStockMove.isPresent()) {
        newStockSeq = newStockMove.get().getStockMoveSeq();
      }
    }

    if (stockMove.getIsWithReturnSurplus() && mustBeSplit) {
      Optional<StockMove> newStockMove =
          copyAndSplitStockMoveReverse(JpaModelHelper.ensureManaged(stockMove), true);
      if (newStockMove.isPresent()) {
        if (newStockSeq != null) {
          newStockSeq = newStockSeq + " " + newStockMove.get().getStockMoveSeq();
        } else {
          newStockSeq = newStockMove.get().getStockMoveSeq();
        }
      }
    }
    computeMasses(stockMove);

    stockMove = stockMoveRepo.find(stockMove.getId());
    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_INCOMING
        && !stockMove.getIsReversion()) {
      partnerProductQualityRatingService.calculate(stockMove);
    }

    return newStockSeq;
  }

  /**
   * Change status select to realized, then save.
   *
   * @param stockMove the stock move to be modified.
   */
  protected void setRealizedStatus(StockMove stockMove) {
    stockMove.setStatusSelect(StockMoveRepository.STATUS_REALIZED);
  }

  public void sendSupplierCancellationMail(StockMove stockMove, Template template)
      throws AxelorException {
    sendMailForStockMove(stockMove, template);
  }

  /**
   * Generate and send mail. Throws exception if the template is not found or if there is an error
   * while generating the message.
   */
  protected void sendMailForStockMove(StockMove stockMove, Template template)
      throws AxelorException {
    if (template == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(StockExceptionMessage.STOCK_MOVE_MISSING_TEMPLATE),
          stockMove);
    }
    try {
      Beans.get(TemplateMessageService.class)
          .generateAndSendMessage(stockMove, JPA.find(Template.class, template.getId()));
    } catch (Exception e) {
      TraceBackService.trace(
          new AxelorMessageException(
              e, stockMove, TraceBackRepository.CATEGORY_CONFIGURATION_ERROR));
    }
  }

  /**
   * Check and raise an exception if the provided stock move is involved in an ongoing inventory.
   *
   * @param stockMove
   * @throws AxelorException
   */
  protected void checkOngoingInventory(StockMove stockMove) throws AxelorException {

    BatchProcessorHelper batchHelper =
        BatchProcessorHelper.builder().flushAfterBatch(false).build();

    Set<Long> stockLocationIds = new HashSet<>();
    Set<Long> productIds = new HashSet<>();
    Long stockMoveId = stockMove.getId();
    Query<StockMoveLine> smlQuery = getStockMoveLineQuery(stockMoveId);

    batchHelper.<StockMoveLine>forEachByQuery(
        smlQuery,
        sml -> {
          StockLocation from = sml.getFromStockLocation();
          StockLocation to = sml.getToStockLocation();
          if (from != null && from.getTypeSelect() != StockLocationRepository.TYPE_VIRTUAL) {
            stockLocationIds.add(from.getId());
            Set<Long> locationIds =
                stockLocationService
                    .getLocationAndAllParentLocationsIdsOrderedFromTheClosestToTheFurthest(from);
            if (locationIds != null) {
              stockLocationIds.addAll(locationIds);
            }
          }
          if (to != null && to.getTypeSelect() != StockLocationRepository.TYPE_VIRTUAL) {
            stockLocationIds.add(to.getId());
            Set<Long> locationIds =
                stockLocationService
                    .getLocationAndAllParentLocationsIdsOrderedFromTheClosestToTheFurthest(to);
            if (locationIds != null) {
              stockLocationIds.addAll(locationIds);
            }
          }

          if (sml.getProduct() != null) {
            productIds.add(sml.getProduct().getId());
          }
        });

    if (stockLocationIds.isEmpty() || productIds.isEmpty()) {
      return;
    }

    InventoryLineRepository inventoryLineRepo = Beans.get(InventoryLineRepository.class);

    InventoryLine inventoryLine =
        inventoryLineRepo
            .all()
            .filter(
                "self.inventory.isStockMoveBlocked = true\n"
                    + "AND self.inventory.stockLocation.id IN (:stockLocationIds)\n"
                    + "AND self.product.id IN (:productList)")
            .bind("stockLocationIds", stockLocationIds)
            .bind("productList", productIds)
            .fetchOne();

    if (inventoryLine != null) {
      throw new AxelorException(
          inventoryLine,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_19),
          inventoryLine.getInventory().getInventorySeq());
    }
  }

  protected void resetMasses(StockMove stockMove) {

    Long stockMoveId = stockMove.getId();
    Query<StockMoveLine> query = getStockMoveLineQuery(stockMoveId);

    BatchProcessorHelper.of()
        .<StockMoveLine>forEachByQuery(query, (StockMoveLine sml) -> sml.setTotalNetMass(null));
  }

  protected void computeMasses(StockMove stockMove) throws AxelorException {
    Company company = Beans.get(CompanyRepository.class).find(stockMove.getCompany().getId());
    StockConfig stockConfig = company.getStockConfig();
    Unit endUnit = stockConfig != null ? stockConfig.getCustomsMassUnit() : null;
    UnitConversionService unitConversionService = Beans.get(UnitConversionService.class);

    final long stockMoveId = stockMove.getId();
    final StockMove[] stockMoveHolder = {stockMoveRepo.find(stockMoveId)};

    Query<StockMoveLine> query =
        stockMoveLineRepo
            .all()
            .filter(
                "self.stockMove.id = :stockMoveId "
                    + "AND self.product IS NOT NULL "
                    + "AND self.product.productTypeSelect = :storable "
                    + "AND self.id > :lastSeenId")
            .bind("stockMoveId", stockMove.getId())
            .bind("storable", ProductRepository.PRODUCT_TYPE_STORABLE)
            .order("id");

    BatchProcessorHelper.of()
        .<StockMoveLine, AxelorException>forEachByQuery(
            query,
            stockMoveLine -> {
              Product product = stockMoveLine.getProduct();
              if (product == null
                  || !ProductRepository.PRODUCT_TYPE_STORABLE.equals(
                      product.getProductTypeSelect())) {
                return;
              }

              boolean massesRequiredForStockMoveLine =
                  stockMoveLineService.checkMassesRequired(stockMoveHolder[0], stockMoveLine);

              if (massesRequiredForStockMoveLine && endUnit == null) {
                throw new AxelorException(
                    stockMoveHolder[0],
                    TraceBackRepository.CATEGORY_NO_VALUE,
                    I18n.get(StockExceptionMessage.STOCK_MOVE_17));
              }

              computeNetMass(stockMoveLine, endUnit, unitConversionService);
              computeTotalNetMass(stockMoveLine, massesRequiredForStockMoveLine);
            },
            () -> stockMoveHolder[0] = stockMoveRepo.find(stockMoveId));
  }

  protected void computeNetMass(
      StockMoveLine stockMoveLine, Unit endUnit, UnitConversionService unitConversionService)
      throws AxelorException {
    BigDecimal netMass = stockMoveLine.getNetMass();
    Product product = stockMoveLine.getProduct();
    if (netMass.signum() == 0) {
      Unit startUnit = product.getMassUnit();
      if (startUnit != null && endUnit != null) {
        netMass =
            unitConversionService.convert(
                startUnit, endUnit, product.getNetMass(), product.getNetMass().scale(), null);
        stockMoveLine.setNetMass(netMass);
      }
    }
  }

  protected void computeTotalNetMass(
      StockMoveLine stockMoveLine, boolean massesRequiredForStockMoveLine) throws AxelorException {
    BigDecimal netMass = stockMoveLine.getNetMass();
    if (netMass.signum() != 0) {
      BigDecimal totalNetMass = netMass.multiply(stockMoveLine.getRealQty());
      stockMoveLine.setTotalNetMass(totalNetMass);
    } else if (massesRequiredForStockMoveLine) {
      throw new AxelorException(
          stockMoveLine.getStockMove(),
          TraceBackRepository.CATEGORY_NO_VALUE,
          I18n.get(StockExceptionMessage.STOCK_MOVE_18));
    }
  }

  @Override
  public boolean mustBeSplit(StockMove stockMove) {
    return stockMoveLineRepo
            .all()
            .filter("self.stockMove.id = :stockMoveId AND self.realQty != self.qty")
            .bind("stockMoveId", stockMove.getId())
            .count()
        > 0;
  }

  @Override
  public Optional<StockMove> copyAndSplitStockMove(StockMove stockMove) throws AxelorException {

    if (stockMove == null || !isNewBackorderLinePossible(stockMove)) {
      return Optional.empty();
    }

    StockMove newStockMove = stockMoveRepo.copy(stockMove, false);

    setOrigin(stockMove, newStockMove);
    newStockMove.setOrigin(stockMove.getOrigin());
    newStockMove.setRealDate(null);
    newStockMove.setStockMoveSeq(
        stockMoveToolService.getSequenceStockMove(
            newStockMove.getTypeSelect(), newStockMove.getCompany(), stockMove));
    newStockMove.setName(
        stockMoveToolService.computeName(
            newStockMove,
            newStockMove.getStockMoveSeq()
                + " "
                + I18n.get(StockExceptionMessage.STOCK_MOVE_7)
                + " "
                + stockMove.getStockMoveSeq()
                + " )"));
    newStockMove.setExTaxTotal(stockMoveToolService.compute(newStockMove));
    newStockMove.setShipmentMode(null);
    newStockMove.setFreightCarrierMode(null);
    newStockMove.setCarrierPartner(null);
    newStockMove.setForwarderPartner(null);
    newStockMove.setIncoterm(null);
    newStockMove.setTrackingNumber(null);
    newStockMove.setModeOfTransport(null);
    newStockMove.setNumOfPackages(0);
    newStockMove.setNumOfPalettes(0);
    newStockMove.setGrossMass(BigDecimal.ZERO);
    newStockMove.setIsIspmRequired(false);
    newStockMove.setIsNeedingConformityCertificate(false);
    newStockMove.setSignatoryUser(null);
    newStockMove.setIsConformityCertifSigned(false);
    newStockMove.setElectronicSignature(null);
    newStockMove.setBackorderId(null);
    newStockMove.setStockMoveOrigin(stockMove);
    newStockMove = stockMoveRepo.save(newStockMove);
    stockMove.setBackorderId(newStockMove.getId());
    stockMoveRepo.save(stockMove);
    final StockMove[] newStockMoveHolder = new StockMove[] {newStockMove};
    BatchProcessorHelper.of()
        .<StockMoveLine, AxelorException>forEachByQuery(
            getStockMoveLineQuery(stockMove.getId()),
            line -> processBackorderLine(line, newStockMoveHolder[0]),
            () -> newStockMoveHolder[0] = stockMoveRepo.find(newStockMoveHolder[0].getId()));
    newStockMove = stockMoveRepo.find(newStockMove.getId());
    plan(newStockMove);
    return Optional.of(stockMoveRepo.find(newStockMove.getId()));
  }

  protected boolean isNewBackorderLinePossible(StockMove stockMove) throws AxelorException {
    return stockMoveLineRepo
            .all()
            .filter("self.stockMove.id = :stockMoveId AND self.qty > self.realQty")
            .bind("stockMoveId", stockMove.getId())
            .count()
        > 0;
  }

  protected StockMoveLine copySplittedStockMoveLine(StockMoveLine stockMoveLine)
      throws AxelorException {
    StockMoveLine newStockMoveLine = stockMoveLineRepo.copy(stockMoveLine, false);

    newStockMoveLine.setQty(stockMoveLine.getQty().subtract(stockMoveLine.getRealQty()));

    stockMoveLineService.fillRealQuantities(
        newStockMoveLine, stockMoveLine.getStockMove(), newStockMoveLine.getQty());
    return newStockMoveLine;
  }

  protected void processBackorderLine(StockMoveLine stockMoveLine, StockMove newStockMove)
      throws AxelorException {
    if (stockMoveLine.getQty().compareTo(stockMoveLine.getRealQty()) <= 0) {
      return;
    }
    StockMoveLine newStockMoveLine = copySplittedStockMoveLine(stockMoveLine);
    newStockMove.addStockMoveLineListItem(newStockMoveLine);

    Product product = newStockMoveLine.getProduct();
    if (product != null) {
      TrackingNumberConfiguration trackingNumberConfiguration =
          (TrackingNumberConfiguration)
              productCompanyService.get(
                  product, "trackingNumberConfiguration", newStockMove.getCompany());

      newStockMoveLine.setTrackingNumber(null);
      stockMoveLineService.assignOrGenerateTrackingNumber(
          newStockMoveLine,
          newStockMove,
          product,
          trackingNumberConfiguration,
          newStockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING
              ? StockMoveLineService.TYPE_SALES
              : StockMoveLineService.TYPE_PURCHASES);
    }
  }

  @Override
  public Optional<StockMove> copyAndSplitStockMoveReverse(StockMove stockMove, boolean split)
      throws AxelorException {
    return copyAndSplitStockMoveReverse(stockMove, stockMove.getStockMoveLineList(), split);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public Optional<StockMove> copyAndSplitStockMoveReverse(
      StockMove stockMove, List<StockMoveLine> stockMoveLines, boolean split)
      throws AxelorException {

    stockMoveLines = MoreObjects.firstNonNull(stockMoveLines, Collections.emptyList());
    StockMove newStockMove =
        createStockMove(
            stockMove.getToAddress(),
            stockMove.getFromAddress(),
            stockMove.getCompany(),
            stockMove.getPartner(),
            stockMove.getToStockLocation(),
            stockMove.getFromStockLocation(),
            null,
            stockMove.getEstimatedDate(),
            null,
            null,
            null,
            null,
            null,
            stockMove.getIncoterm(),
            0);

    copyStockMoveLines(newStockMove, stockMoveLines, split);

    List<StockMoveLine> newStockMoveLineList = newStockMove.getStockMoveLineList();

    if (ObjectUtils.isEmpty(newStockMoveLineList)) {
      return Optional.empty();
    }

    reverseStockMoveLineStockLocation(newStockMoveLineList);

    fillNewStockMoveFields(newStockMove, stockMove);

    return Optional.of(stockMoveRepo.save(newStockMove));
  }

  protected void reverseStockMoveLineStockLocation(List<StockMoveLine> newStockMoveLineList) {
    for (StockMoveLine stockMoveLine : newStockMoveLineList) {

      StockLocation toStockLocation = stockMoveLine.getToStockLocation();
      StockLocation fromStockLocation = stockMoveLine.getFromStockLocation();

      stockMoveLine.setFromStockLocation(toStockLocation);
      stockMoveLine.setToStockLocation(fromStockLocation);
    }
  }

  protected void copyStockMoveLines(
      StockMove newStockMove, List<StockMoveLine> stockMoveLines, boolean split) {
    for (StockMoveLine stockMoveLine : stockMoveLines) {
      if (!split || stockMoveLine.getRealQty().compareTo(stockMoveLine.getQty()) > 0) {
        newStockMove.addStockMoveLineListItem(copyStockMoveLine(stockMoveLine, split));
      }
    }
  }

  protected StockMoveLine copyStockMoveLine(StockMoveLine stockMoveLine, boolean split) {
    StockMoveLine newStockMoveLine = stockMoveLineRepo.copy(stockMoveLine, false);

    if (split) {
      newStockMoveLine.setQty(stockMoveLine.getRealQty().subtract(stockMoveLine.getQty()));
      newStockMoveLine.setRealQty(newStockMoveLine.getQty());
    } else {
      newStockMoveLine.setQty(stockMoveLine.getRealQty());
      newStockMoveLine.setRealQty(stockMoveLine.getRealQty());
    }
    return newStockMoveLine;
  }

  protected void fillNewStockMoveFields(StockMove newStockMove, StockMove stockMove)
      throws AxelorException {
    if (stockMove.getToAddress() != null) {
      newStockMove.setFromAddress(stockMove.getToAddress());
    }

    setStockMoveTypeSelect(newStockMove, stockMove);

    newStockMove.setStockMoveSeq(
        stockMoveToolService.getSequenceStockMove(
            newStockMove.getTypeSelect(), newStockMove.getCompany(), stockMove));

    setStockMoveName(newStockMove, stockMove);

    if (stockMove.getPartner() != null) {
      newStockMove.setShipmentMode(stockMove.getPartner().getShipmentMode());
      newStockMove.setFreightCarrierMode(stockMove.getPartner().getFreightCarrierMode());
      newStockMove.setCarrierPartner(stockMove.getPartner().getCarrierPartner());
    }
    newStockMove.setIsReversion(!stockMove.getIsReversion());
    newStockMove.setReversionOriginStockMove(stockMove);
    newStockMove.setFromAddressStr(stockMove.getToAddressStr());
    newStockMove.setNote(stockMove.getNote());
    newStockMove.setNumOfPackages(stockMove.getNumOfPackages());
    newStockMove.setNumOfPalettes(stockMove.getNumOfPalettes());
    newStockMove.setGrossMass(stockMove.getGrossMass());
    newStockMove.setExTaxTotal(stockMoveToolService.compute(newStockMove));
    newStockMove.setIsWithBackorder(stockMove.getIsWithBackorder());
    newStockMove.setOrigin(stockMove.getOrigin());
    setOrigin(stockMove, newStockMove);
    newStockMove.setGroupProductsOnPrintings(stockMove.getGroupProductsOnPrintings());
  }

  protected void setStockMoveTypeSelect(StockMove newStockMove, StockMove stockMove) {
    switch (stockMove.getTypeSelect()) {
      case StockMoveRepository.TYPE_INCOMING:
        newStockMove.setTypeSelect(StockMoveRepository.TYPE_OUTGOING);
        break;
      case StockMoveRepository.TYPE_OUTGOING:
        newStockMove.setTypeSelect(StockMoveRepository.TYPE_INCOMING);
        break;
      default:
        newStockMove.setTypeSelect(StockMoveRepository.TYPE_INTERNAL);
        break;
    }
  }

  protected void setStockMoveName(StockMove newStockMove, StockMove stockMove) {
    newStockMove.setName(
        stockMoveToolService.computeName(
            newStockMove,
            String.format(
                I18n.get(StockExceptionMessage.STOCK_MOVE_8),
                newStockMove.getStockMoveSeq(),
                stockMove.getStockMoveSeq())));
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void cancel(StockMove stockMove, CancelReason cancelReason) throws AxelorException {
    List<Integer> authorizedStatus = new ArrayList<>();
    authorizedStatus.add(StockMoveRepository.STATUS_PLANNED);
    authorizedStatus.add(StockMoveRepository.STATUS_REALIZED);
    if (stockMove.getStatusSelect() == null
        || !authorizedStatus.contains(stockMove.getStatusSelect())) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_CANCEL_WRONG_STATUS));
    }
    applyCancelReason(stockMove, cancelReason);
    cancel(stockMove);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void cancel(StockMove stockMove) throws AxelorException {
    LOG.debug("Stock move cancel : {} ", stockMove.getStockMoveSeq());
    checkReversionStatus(stockMove);
    int initialStatus = stockMove.getStatusSelect();
    setCancelStatus(stockMove);

    if (initialStatus == StockMoveRepository.STATUS_PLANNED) {
      stockMoveLineService.updateLocations(
          initialStatus,
          StockMoveRepository.STATUS_CANCELED,
          getPlannedStockMoveLineIds(stockMove, false),
          stockMove.getEstimatedDate(),
          false,
          false);
    } else {
      stockMoveLineService.updateLocations(
          initialStatus,
          StockMoveRepository.STATUS_CANCELED,
          stockMove.getStockMoveLineList().stream()
              .map(StockMoveLine::getId)
              .collect(Collectors.toSet()),
          stockMove.getEstimatedDate(),
          true,
          true);
      stockMove.setRealDate(appBaseService.getTodayDate(stockMove.getCompany()));
      Set<Long> productIds =
          stockMove.getStockMoveLineList().stream()
              .map(StockMoveLine::getProduct)
              .filter(p -> p != null)
              .map(Product::getId)
              .collect(Collectors.toSet());
      weightedAveragePriceService.resetAvgPriceForProducts(productIds);
    }

    clearPlannedStockMoveLine(stockMove, false);
    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_INCOMING
        && initialStatus == StockMoveRepository.STATUS_REALIZED) {
      partnerProductQualityRatingService.undoCalculation(stockMove);
    }
  }

  @Override
  public void checkReversionStatus(StockMove stockMove) throws AxelorException {
    if (stockMove == null || stockMove.getId() == null) {
      return;
    }
    List<StockMove> reversionStockMoveList =
        stockMoveRepo
            .all()
            .filter(
                "self.reversionOriginStockMove.id = :stockMoveId"
                    + " AND self.statusSelect IN (:planned, :realized)")
            .bind("stockMoveId", stockMove.getId())
            .bind("planned", StockMoveRepository.STATUS_PLANNED)
            .bind("realized", StockMoveRepository.STATUS_REALIZED)
            .order("stockMoveSeq")
            .fetch();
    if (reversionStockMoveList.isEmpty()) {
      return;
    }
    throw new AxelorException(
        stockMove,
        TraceBackRepository.CATEGORY_INCONSISTENCY,
        String.format(
            I18n.get(StockExceptionMessage.STOCK_MOVE_CANCEL_WRONG_REVERSION_STATUS),
            stockMove.getStockMoveSeq(),
            reversionStockMoveList.stream()
                .map(StockMove::getStockMoveSeq)
                .collect(Collectors.joining(", "))));
  }

  /**
   * Change status select to cancel, then save.
   *
   * @param stockMove the stock move to be modified.
   */
  protected void setCancelStatus(StockMove stockMove) {
    stockMove.setStatusSelect(StockMoveRepository.STATUS_CANCELED);
    stockMoveRepo.save(stockMove);
  }

  @Override
  @Transactional
  public void splitStockMoveLines(
      StockMove stockMove, List<StockMoveLine> stockMoveLines, BigDecimal splitQty)
      throws AxelorException {

    if (CollectionUtils.isEmpty(stockMoveLines)) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_NO_VALUE, I18n.get(StockExceptionMessage.STOCK_MOVE_15));
    }

    for (StockMoveLine moveLine : stockMoveLines) {
      moveLine = stockMoveLineRepo.find(moveLine.getId());
      BigDecimal totalQty = moveLine.getQty();
      BigDecimal remainder = totalQty.remainder(splitQty);

      if (remainder.compareTo(BigDecimal.ZERO) == 0) {
        splitLine(stockMove, splitQty, moveLine, totalQty);
      } else {
        splitLine(stockMove, splitQty, moveLine, totalQty);
        copyLine(stockMove, moveLine, remainder);
      }
    }
    stockMoveRepo.save(stockMove);
  }

  protected void splitLine(
      StockMove stockMove, BigDecimal splitQty, StockMoveLine moveLine, BigDecimal totalQty) {
    moveLine.setQty(splitQty);
    moveLine.setRealQty(splitQty);
    moveLine.setTotalNetMass(moveLine.getNetMass().multiply(splitQty));

    int limit = totalQty.divide(splitQty, RoundingMode.HALF_UP).intValue();
    for (int counter = 1; counter < limit; counter++) {
      copyLine(stockMove, moveLine, splitQty);
    }
  }

  protected void copyLine(StockMove stockMove, StockMoveLine moveLine, BigDecimal remainder) {
    StockMoveLine newLine = stockMoveLineRepo.copy(moveLine, false);
    newLine.setQty(remainder);
    newLine.setRealQty(remainder);
    moveLine.setTotalNetMass(moveLine.getNetMass().multiply(remainder));
    stockMove.addStockMoveLineListItem(newLine);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public StockMove splitInto2(
      StockMove originalStockMove, List<StockMoveLine> modifiedStockMoveLines)
      throws AxelorException {

    int originalStatusSelect = originalStockMove.getStatusSelect();

    if (originalStatusSelect == StockMoveRepository.STATUS_PLANNED) {
      cancel(originalStockMove);
      goBackToDraft(originalStockMove);
    }

    // Copy this stock move
    StockMove newStockMove = stockMoveRepo.copy(originalStockMove, false);
    newStockMove.setStockMoveLineList(new ArrayList<>());

    modifiedStockMoveLines =
        modifiedStockMoveLines.stream()
            .filter(
                stockMoveLine ->
                    stockMoveLine.getQty().compareTo(BigDecimal.ZERO) != 0
                        && stockMoveLine.getLineTypeSelect() == StockMoveLineRepository.TYPE_NORMAL)
            .collect(Collectors.toList());
    for (StockMoveLine moveLine : modifiedStockMoveLines) {

      // find the original move line to update it
      Optional<StockMoveLine> correspondingMoveLine =
          originalStockMove.getStockMoveLineList().stream()
              .filter(stockMoveLine -> stockMoveLine.getId().equals(moveLine.getId()))
              .findFirst();
      if (BigDecimal.ZERO.compareTo(moveLine.getQty()) > 0
          || (correspondingMoveLine.isPresent()
              && moveLine.getQty().compareTo(correspondingMoveLine.get().getRealQty()) > 0)) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY,
            I18n.get(StockExceptionMessage.STOCK_MOVE_16),
            originalStockMove);
      }

      if (correspondingMoveLine.isPresent()) {
        newStockMove.addStockMoveLineListItem(
            createSplitStockMoveLine(originalStockMove, correspondingMoveLine.get(), moveLine));
      }
    }

    if (!newStockMove.getStockMoveLineList().isEmpty()) {
      newStockMove.setExTaxTotal(stockMoveToolService.compute(newStockMove));
      newStockMove = stockMoveRepo.save(newStockMove);

      originalStockMove = stockMoveRepo.save(originalStockMove);
      BigDecimal exTaxTotal = stockMoveToolService.compute(originalStockMove);
      originalStockMove = JpaModelHelper.ensureManaged(originalStockMove);
      originalStockMove.setExTaxTotal(exTaxTotal);
      originalStockMove = stockMoveRepo.save(originalStockMove);

      if (originalStatusSelect == StockMoveRepository.STATUS_PLANNED) {
        plan(originalStockMove);
        plan(newStockMove);
      }
      return newStockMove;
    } else {
      return null;
    }
  }

  /**
   * Create the stock move line for the stock move generated by {@link this#splitInto2(StockMove,
   * List)}.
   *
   * @param originalStockMove the original stock move
   * @param originalStockMoveLine the original stock move line
   * @param modifiedStockMoveLine the modified stock move line corresponding to the original stock
   *     move line
   * @return the unsaved generated stock move line
   */
  protected StockMoveLine createSplitStockMoveLine(
      StockMove originalStockMove,
      StockMoveLine originalStockMoveLine,
      StockMoveLine modifiedStockMoveLine) {

    StockMoveLine newStockMoveLine = stockMoveLineRepo.copy(originalStockMoveLine, false);
    BigDecimal netMass = originalStockMoveLine.getNetMass();
    BigDecimal qty = modifiedStockMoveLine.getQty();
    newStockMoveLine.setQty(qty);
    newStockMoveLine.setRealQty(qty);
    newStockMoveLine.setTotalNetMass(netMass.multiply(qty));
    newStockMoveLine.setUnitPriceUntaxed(modifiedStockMoveLine.getUnitPriceUntaxed());

    // Update quantity in original stock move.
    // If the remaining quantity is 0, remove the stock move line
    BigDecimal remainingQty = originalStockMoveLine.getQty().subtract(qty);
    if (BigDecimal.ZERO.compareTo(remainingQty) == 0) {
      // Remove the stock move line
      originalStockMove.removeStockMoveLineListItem(originalStockMoveLine);
    } else {
      originalStockMoveLine.setQty(remainingQty);
      originalStockMoveLine.setRealQty(remainingQty);
      originalStockMoveLine.setTotalNetMass(netMass.multiply(remainingQty));
    }
    TrackingNumber trackingNumber = originalStockMoveLine.getTrackingNumber();
    if (trackingNumber != null) {
      trackingNumber.setOriginStockMoveLine(newStockMoveLine);
    }

    return newStockMoveLine;
  }

  @Override
  @Transactional
  public void copyQtyToRealQty(StockMove stockMove) {
    if (stockMove == null) {
      return;
    }

    if (stockMove.getId() != null) {
      Query<StockMoveLine> query = getStockMoveLineQuery(stockMove.getId());
      BatchProcessorHelper.of()
          .<StockMoveLine>forEachByQuery(
              query,
              line -> stockMoveLineService.fillRealQuantities(line, stockMove, line.getQty()));
    }
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public Optional<StockMove> generateReversion(StockMove stockMove) throws AxelorException {

    LOG.debug(
        "Creation of a reversed stock move of the stock move : {} ",
        new Object[] {stockMove.getStockMoveSeq()});

    return copyAndSplitStockMoveReverse(stockMove, false);
  }

  @Override
  public List<Map<String, Object>> getStockPerDate(
      Long locationId, Long productId, LocalDate fromDate, LocalDate toDate) {

    List<Map<String, Object>> stock = new ArrayList<>();

    while (!fromDate.isAfter(toDate)) {
      Double qty = getStock(locationId, productId, fromDate);
      Map<String, Object> dateStock = new HashMap<>();
      dateStock.put("$date", fromDate);
      dateStock.put("$qty", new BigDecimal(qty));
      stock.add(dateStock);
      fromDate = fromDate.plusDays(1);
    }

    return stock;
  }

  protected Double getStock(Long locationId, Long productId, LocalDate date) {
    BigDecimal[] incomingQty = new BigDecimal[] {BigDecimal.ZERO};
    BigDecimal[] outgoingQty = new BigDecimal[] {BigDecimal.ZERO};

    Query<StockMoveLine> incomingQuery =
        stockMoveLineRepo
            .all()
            .filter(
                "self.product.id = :productId "
                    + "AND self.toStockLocation.id = :locationId "
                    + "AND self.stockMove.statusSelect != :canceledStatus "
                    + "AND (self.stockMove.estimatedDate <= :date OR self.stockMove.realDate <= :date) "
                    + "AND self.id > :lastSeenId")
            .bind("productId", productId)
            .bind("locationId", locationId)
            .bind("canceledStatus", StockMoveRepository.STATUS_CANCELED)
            .bind("date", date)
            .order("id");

    Query<StockMoveLine> outgoingQuery =
        stockMoveLineRepo
            .all()
            .filter(
                "self.product.id = :productId "
                    + "AND self.fromStockLocation.id = :locationId "
                    + "AND self.stockMove.statusSelect != :canceledStatus "
                    + "AND (self.stockMove.estimatedDate <= :date OR self.stockMove.realDate <= :date) "
                    + "AND self.id > :lastSeenId")
            .bind("productId", productId)
            .bind("locationId", locationId)
            .bind("canceledStatus", StockMoveRepository.STATUS_CANCELED)
            .bind("date", date)
            .order("id");

    BatchProcessorHelper.builder()
        .flushAfterBatch(false)
        .clearEveryNBatch(0)
        .build()
        .<StockMoveLine>forEachByQuery(
            incomingQuery, line -> incomingQty[0] = incomingQty[0].add(line.getQty()));

    BatchProcessorHelper.builder()
        .flushAfterBatch(false)
        .clearEveryNBatch(0)
        .build()
        .<StockMoveLine>forEachByQuery(
            outgoingQuery, line -> outgoingQty[0] = outgoingQty[0].add(line.getQty()));

    return incomingQty[0].subtract(outgoingQty[0]).doubleValue();
  }

  @Override
  public List<StockMoveLine> changeConformityStockMove(StockMove stockMove) {
    List<StockMoveLine> stockMoveLineList = stockMove.getStockMoveLineList();

    if (stockMoveLineList != null) {
      for (StockMoveLine stockMoveLine : stockMoveLineList) {
        stockMoveLine.setConformitySelect(stockMove.getConformitySelect());
      }
    }

    return stockMoveLineList;
  }

  @Override
  public Integer changeConformityStockMoveLine(StockMove stockMove) {
    Integer stockMoveConformitySelect;
    List<StockMoveLine> stockMoveLineList = stockMove.getStockMoveLineList();

    if (stockMoveLineList != null) {
      stockMoveConformitySelect = StockMoveRepository.CONFORMITY_COMPLIANT;

      for (StockMoveLine stockMoveLine : stockMoveLineList) {
        Integer conformitySelect = stockMoveLine.getConformitySelect();

        if (!conformitySelect.equals(StockMoveRepository.CONFORMITY_COMPLIANT)) {
          stockMoveConformitySelect = conformitySelect;
          if (conformitySelect.equals(StockMoveRepository.CONFORMITY_NON_COMPLIANT)) {
            break;
          }
        }
      }
    } else {
      stockMoveConformitySelect = StockMoveRepository.CONFORMITY_NONE;
    }

    stockMove.setConformitySelect(stockMoveConformitySelect);
    return stockMoveConformitySelect;
  }

  @Override
  public Map<String, Object> viewDirection(StockMove stockMove) throws AxelorException {

    String fromAddressStr = stockMove.getFromAddressStr();
    String toAddressStr = stockMove.getToAddressStr();

    String dString;
    String aString;
    BigDecimal dLat = BigDecimal.ZERO;
    BigDecimal dLon = BigDecimal.ZERO;
    BigDecimal aLat = BigDecimal.ZERO;
    BigDecimal aLon = BigDecimal.ZERO;
    if (Strings.isNullOrEmpty(fromAddressStr)) {
      Address fromAddress = stockMove.getCompany().getAddress();
      dString = fromAddress.getAddressL4() + " ," + fromAddress.getAddressL6();
      dLat = fromAddress.getLatit();
      dLon = fromAddress.getLongit();
    } else {
      dString = fromAddressStr.replace('\n', ' ');
    }
    if (toAddressStr == null) {
      Address toAddress = stockMove.getCompany().getAddress();
      aString = toAddress.getAddressL4() + " ," + toAddress.getAddressL6();
      aLat = toAddress.getLatit();
      aLon = toAddress.getLongit();
    } else {
      aString = toAddressStr.replace('\n', ' ');
    }
    if (Strings.isNullOrEmpty(dString) || Strings.isNullOrEmpty(aString)) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(StockExceptionMessage.STOCK_MOVE_11));
    }
    Map<String, Object> result;
    if (appBaseService.getAppBase().getMapApiSelect()
        == AppBaseRepository.MAP_API_OPEN_STREET_MAP) {
      result =
          Beans.get(MapOsmService.class)
              .getDirectionMapOsm(dString, dLat, dLon, aString, aLat, aLon);
    } else {
      result =
          Beans.get(MapGoogleService.class)
              .getDirectionMapGoogle(dString, dLat, dLon, aString, aLat, aLon);
    }
    if (result == null) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(StockExceptionMessage.STOCK_MOVE_13),
          dString,
          aString);
    }
    return result;
  }

  @Transactional(rollbackOn = {Exception.class})
  protected void applyCancelReason(StockMove stockMove, CancelReason cancelReason)
      throws AxelorException {
    if (cancelReason == null) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(StockExceptionMessage.CANCEL_REASON_MISSING));
    }
    if (!StockMove.class.getCanonicalName().equals(cancelReason.getApplicationType())) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.CANCEL_REASON_BAD_TYPE));
    }
    stockMove.setCancelReason(cancelReason);
  }

  @Override
  public void setAvailableStatus(StockMove stockMove) throws AxelorException {
    List<StockMoveLine> stockMoveLineList = stockMove.getStockMoveLineList();
    if (stockMoveLineList == null) {
      stockMove.setAvailableStatusSelect(null);
      return;
    }

    for (StockMoveLine stockMoveLine : stockMoveLineList) {
      stockMoveLineService.setAvailableStatus(stockMoveLine, stockMove);
    }

    setAvailableStatusSelectFromStockMoveLines(stockMove);
  }

  @Override
  public void setAvailableStatusSelect(StockMove stockMove) throws AxelorException {
    if (stockMove == null || stockMove.getStockMoveLineList() == null) {
      return;
    }

    for (StockMoveLine stockMoveLine : stockMove.getStockMoveLineList()) {
      if (stockMoveLine == null || mustIgnoreForAvailableStatusSelect(stockMoveLine)) {
        continue;
      }

      stockMoveLineService.updateAvailableQty(stockMoveLine, stockMoveLine.getFromStockLocation());
    }
    setAvailableStatusSelectFromStockMoveLines(stockMove);
  }

  protected void setAvailableStatusSelectFromStockMoveLines(StockMove stockMove) {
    int available = 0;
    int availableForProduct = 0;
    int missing = 0;

    for (StockMoveLine stockMoveLine : stockMove.getStockMoveLineList()) {
      if (stockMoveLine == null || mustIgnoreForAvailableStatusSelect(stockMoveLine)) {
        continue;
      }

      Product product = stockMoveLine.getProduct();
      BigDecimal qty = stockMoveLine.getQty();

      if (qty == null) {
        continue;
      }

      if (stockMoveLine.getAvailableQty().compareTo(stockMoveLine.getRealQty()) >= 0
          || product != null && !product.getStockManaged()) {
        available++;
      } else if (stockMoveLine.getAvailableQtyForProduct().compareTo(stockMoveLine.getRealQty())
          >= 0) {
        availableForProduct++;
      } else if (stockMoveLine.getAvailableQty().compareTo(stockMoveLine.getRealQty()) < 0
          && stockMoveLine.getAvailableQtyForProduct().compareTo(stockMoveLine.getRealQty()) < 0) {
        missing++;
      }
    }

    if ((available > 0 || availableForProduct > 0) && missing == 0) {
      stockMove.setAvailableStatusSelect(StockMoveRepository.STATUS_AVAILABLE);
    } else if ((available > 0 || availableForProduct > 0) && missing > 0) {
      stockMove.setAvailableStatusSelect(StockMoveRepository.STATUS_PARTIALLY_AVAILABLE);
    } else if (available == 0 && availableForProduct == 0 && missing > 0) {
      stockMove.setAvailableStatusSelect(StockMoveRepository.STATUS_UNAVAILABLE);
    } else {
      stockMove.setAvailableStatusSelect(null);
    }
  }

  protected boolean mustIgnoreForAvailableStatusSelect(StockMoveLine stockMoveLine) {
    return stockMoveLine.getProduct() != null
            && stockMoveLine.getProduct().getProductTypeSelect() != null
            && stockMoveLine
                .getProduct()
                .getProductTypeSelect()
                .equals(ProductRepository.PRODUCT_TYPE_SERVICE)
        || stockMoveLine.getFromStockLocation() != null
            && stockMoveLine.getFromStockLocation().getTypeSelect()
                == StockLocationRepository.TYPE_VIRTUAL;
  }

  @Override
  @Transactional
  public void setPickingStockMoveEditDate(StockMove stockMove, String userType) {
    if ((!stockMove.getPickingIsEdited() || stockMove.getPickingEditDate() == null)
        && stockMove.getStatusSelect() == StockMoveRepository.STATUS_PLANNED
        && StockMoveRepository.USER_TYPE_SENDER.equals(userType)) {
      stockMove.setPickingEditDate(appBaseService.getTodayDate(stockMove.getCompany()));
      stockMove.setPickingIsEdited(true);
    }
  }

  @Override
  public void setPickingStockMovesEditDate(List<Long> ids, String userType) {
    if (ids != null && StockMoveRepository.USER_TYPE_SENDER.equals(userType)) {
      for (Long id : ids) {
        StockMove stockMove = stockMoveRepo.find(id);
        if (stockMove != null) {
          setPickingStockMoveEditDate(stockMove, userType);
        }
      }
    }
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void updateStocks(StockMove stockMove) throws AxelorException {
    if (stockMove.getStatusSelect() != StockMoveRepository.STATUS_PLANNED) {
      return;
    }
    List<StockMoveLine> savedStockMoveLineList =
        Optional.ofNullable(stockMove.getPlannedStockMoveLineList()).orElse(new ArrayList<>());
    List<StockMoveLine> stockMoveLineList =
        Optional.ofNullable(stockMove.getStockMoveLineList()).orElse(new ArrayList<>());

    stockMoveLineService.updateLocations(
        StockMoveRepository.STATUS_PLANNED,
        StockMoveRepository.STATUS_CANCELED,
        savedStockMoveLineList,
        stockMove.getEstimatedDate(),
        false,
        false);

    stockMoveLineService.updateLocations(
        StockMoveRepository.STATUS_DRAFT,
        StockMoveRepository.STATUS_PLANNED,
        stockMoveLineList,
        stockMove.getEstimatedDate(),
        true,
        true);

    stockMove.clearPlannedStockMoveLineList();
    for (StockMoveLine stockMoveLine : stockMoveLineList) {
      StockMoveLine stockMoveLineCopy = stockMoveLineRepo.copy(stockMoveLine, false);
      stockMoveLineCopy.setArchived(true);
      stockMove.addPlannedStockMoveLineListItem(stockMoveLineCopy);
    }
  }

  @Override
  @Transactional
  public void updateProductNetMass(StockMove stockMove) {
    if (stockMove.getStockMoveLineList() != null) {
      for (StockMoveLine stockMoveLine : stockMove.getStockMoveLineList()) {
        if (stockMoveLine.getProduct() != null) {
          Product product = productRepository.find(stockMoveLine.getProduct().getId());
          stockMoveLine.setNetMass(product.getNetMass());
          stockMoveLineRepo.save(stockMoveLine);
        }
      }
    }
  }

  @Override
  public StockLocation getFromStockLocation(StockMove stockMove) throws AxelorException {
    StockLocation fromStockLocation = null;
    Company company = stockMove.getCompany();
    if (stockMove == null || company == null) {
      return null;
    }
    StockConfig stockConfig = stockConfigService.getStockConfig(company);

    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_INCOMING) {
      fromStockLocation =
          partnerStockSettingsService.getDefaultExternalStockLocation(
              stockMove.getPartner(), company, null);

      if (fromStockLocation == null) {
        if (stockMove.getIsReversion()) {
          fromStockLocation = stockConfigService.getCustomerVirtualStockLocation(stockConfig);
        } else {
          fromStockLocation = stockConfigService.getSupplierVirtualStockLocation(stockConfig);
        }
      }
    } else if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING) {
      fromStockLocation =
          partnerStockSettingsService.getDefaultStockLocation(
              stockMove.getPartner(), company, null);

      if (fromStockLocation == null) {
        if (stockMove.getIsReversion()) {
          fromStockLocation = stockConfigService.getReceiptDefaultStockLocation(stockConfig);
        } else {
          fromStockLocation = stockConfigService.getPickupDefaultStockLocation(stockConfig);
        }
      }
    }
    return fromStockLocation;
  }

  @Override
  public StockLocation getToStockLocation(StockMove stockMove) throws AxelorException {
    StockLocation toStockLocation = null;
    Company company = stockMove.getCompany();
    if (stockMove == null || company == null) {
      return null;
    }
    StockConfig stockConfig = stockConfigService.getStockConfig(company);

    if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_INCOMING) {
      toStockLocation =
          partnerStockSettingsService.getDefaultStockLocation(
              stockMove.getPartner(), company, null);

      if (toStockLocation == null) {
        if (stockMove.getIsReversion()) {
          toStockLocation = stockConfigService.getPickupDefaultStockLocation(stockConfig);
        } else {
          toStockLocation = stockConfigService.getReceiptDefaultStockLocation(stockConfig);
        }
      }
    } else if (stockMove.getTypeSelect() == StockMoveRepository.TYPE_OUTGOING) {
      toStockLocation =
          partnerStockSettingsService.getDefaultExternalStockLocation(
              stockMove.getPartner(), company, null);

      if (toStockLocation == null) {
        if (stockMove.getIsReversion()) {
          toStockLocation = stockConfigService.getSupplierVirtualStockLocation(stockConfig);
        } else {
          toStockLocation = stockConfigService.getCustomerVirtualStockLocation(stockConfig);
        }
      }
    }
    return toStockLocation;
  }

  @Override
  public void setOrigin(StockMove oldStockMove, StockMove newStockMove) {
    if (oldStockMove.getInventory() != null) {
      newStockMove.setInventory(oldStockMove.getInventory());
    } else if (oldStockMove.getStockCorrection() != null) {
      newStockMove.setStockCorrection(oldStockMove.getStockCorrection());
    }
  }

  @Override
  public void changeLinesFromStockLocation(StockMove stockMove, StockLocation stockLocation) {
    List<StockMoveLine> stockMoveLineList = stockMove.getStockMoveLineList();
    if (appStockService.getAppStock().getIsManageStockLocationOnStockMoveLine()
        || CollectionUtils.isEmpty(stockMoveLineList)) {
      return;
    }
    stockMove.getStockMoveLineList().forEach(line -> line.setFromStockLocation(stockLocation));
  }

  @Override
  public void changeLinesToStockLocation(StockMove stockMove, StockLocation stockLocation) {
    List<StockMoveLine> stockMoveLineList = stockMove.getStockMoveLineList();
    if (appStockService.getAppStock().getIsManageStockLocationOnStockMoveLine()
        || CollectionUtils.isEmpty(stockMoveLineList)) {
      return;
    }
    stockMoveLineList.forEach(line -> line.setToStockLocation(stockLocation));
  }

  @Override
  public void checkPrintingSettings(StockMove stockMove) throws AxelorException {
    if (stockMove.getPrintingSettings() == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          String.format(
              I18n.get(StockExceptionMessage.STOCK_MOVES_MISSING_PRINTING_SETTINGS),
              stockMove.getStockMoveSeq()),
          stockMove);
    }
  }

  @Override
  public Optional<StockMove> generateNewStockMove(StockMove stockMove) throws AxelorException {

    LOG.debug("Creation of a new stock move from the stock move {}", stockMove.getStockMoveSeq());

    return copyAndSplitStockMoveReverse(stockMove, false);
  }

  @Override
  public void setMergedStatus(StockMove stockMove) throws AxelorException {
    int initialStatus = stockMove.getStatusSelect();
    stockMove.setStatusSelect(StockMoveRepository.STATUS_MERGED);
    if (initialStatus == StockMoveRepository.STATUS_PLANNED) {
      stockMoveRepo.save(stockMove);
      stockMoveLineService.updateLocations(
          initialStatus,
          StockMoveRepository.STATUS_CANCELED,
          getPlannedStockMoveLineIds(stockMove, false),
          stockMove.getEstimatedDate(),
          false,
          false);
      clearPlannedStockMoveLine(stockMove, false);
    }
  }

  @Override
  public StockLocation getToStockLocationOutsource(StockMove stockMove) throws AxelorException {

    if (stockMove == null) {
      return null;
    }
    if (stockMove.getCompany() == null) {
      return null;
    }

    Company company = stockMove.getCompany();
    StockConfig stockConfig = stockConfigService.getStockConfig(company);

    return stockConfig.getVirtualOutsourcingStockLocation();
  }

  @Override
  @Transactional(rollbackOn = Exception.class)
  public void addStockMovesToLogisticalForm(
      LogisticalForm logisticalForm, List<StockMove> stockMoveList) throws AxelorException {
    StockConfig stockConfig = stockConfigService.getStockConfig(logisticalForm.getCompany());
    Partner deliverToCustomerPartner = logisticalForm.getDeliverToCustomerPartner();

    for (StockMove stockMove : stockMoveList) {

      if (!stockConfig.getIsLogisticalFormMultiClientsEnabled()
          && deliverToCustomerPartner != null
          && stockMove.getPartner() != null
          && !stockMove.getPartner().equals(deliverToCustomerPartner)) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY,
            I18n.get(StockExceptionMessage.LOGISTICAL_FORM_PARTNER_MISMATCH));
      }

      if (stockMove.getStatusSelect() != StockMoveRepository.STATUS_PLANNED) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY,
            I18n.get(StockExceptionMessage.LOGISTICAL_FORM_STATUS_MISMATCH));
      }
      logisticalForm.addStockMoveListItem(stockMove);
    }
  }

  protected void fillRealizeWapPriceForStockMove(StockMove stockMove) throws AxelorException {

    Long stockMoveId = stockMove.getId();
    Query<StockMoveLine> query = getStockMoveLineQuery(stockMoveId);

    BatchProcessorHelper.of()
        .<StockMoveLine, AxelorException>forEachByQuery(
            query, stockMoveLineService::fillRealizeWapPrice);
  }

  protected void storeCustomsCodesForStockMove(StockMove stockMove) throws AxelorException {

    Long stockMoveId = stockMove.getId();
    Query<StockMoveLine> query = getStockMoveLineQuery(stockMoveId);

    BatchProcessorHelper.of()
        .<StockMoveLine, AxelorException>forEachByQuery(
            query, stockMoveLineService::storeCustomsCodes);
  }

  protected Set<Long> getStockMoveLineIds(StockMove stockMove) {
    final Set<Long> lineIds = new LinkedHashSet<>();
    final long stockMoveId = stockMove.getId();
    BatchProcessorHelper.builder()
        .flushAfterBatch(false)
        .build()
        .<StockMoveLine>forEachByQuery(
            getStockMoveLineQuery(stockMoveId), line -> lineIds.add(line.getId()));
    return lineIds;
  }

  protected Set<Long> getPlannedStockMoveLineIds(StockMove stockMove, boolean clearOnEachBatch) {
    final Set<Long> plannedLineIds = new LinkedHashSet<>();
    int clearOnBatch = clearOnEachBatch ? 1 : 0;
    BatchProcessorHelper.builder()
        .clearEveryNBatch(clearOnBatch)
        .flushAfterBatch(false)
        .build()
        .<StockMoveLine>forEachByQuery(
            getPlannedStockMoveLineQuery(stockMove.getId()),
            line -> plannedLineIds.add(line.getId()));
    return plannedLineIds;
  }

  protected Query<StockMoveLine> getPlannedStockMoveLineQuery(final long stockMoveId) {
    return stockMoveLineRepo
        .all()
        .filter("self.plannedStockMove.id = :stockMoveId AND self.id > :lastSeenId")
        .bind("stockMoveId", stockMoveId)
        .order("id");
  }

  protected Query<StockMoveLine> getStockMoveLineQuery(final long stockMoveId) {
    return stockMoveLineRepo
        .all()
        .filter("self.stockMove.id = :stockMoveId AND self.id > :lastSeenId")
        .bind("stockMoveId", stockMoveId)
        .order("id");
  }

  protected void checkSupplierDeliveryDate(StockMove stockMove) throws AxelorException {
    LocalDate supplierDeliveryDate = stockMove.getSupplierDeliveryDate();
    if (stockMove.getTypeSelect() != StockMoveRepository.TYPE_INCOMING
        || stockMove.getIsReversion()
        || supplierDeliveryDate == null) {
      return;
    }
    LocalDate realizationDate =
        stockMove.getRealDate() != null
            ? stockMove.getRealDate()
            : appBaseService.getTodayDate(stockMove.getCompany());
    if (supplierDeliveryDate.isAfter(realizationDate)) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_SUPPLIER_DELIVERY_DATE_AFTER_REALIZATION));
    }
    if (stockMove.getSupplierShipmentDate() != null
        && supplierDeliveryDate.isBefore(stockMove.getSupplierShipmentDate())) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_SUPPLIER_DELIVERY_DATE_BEFORE_SHIPMENT));
    }
  }

  @Override
  public void checkSupplierDeliveryDateLocked(StockMove stockMove) throws AxelorException {
    if (stockMove.getId() == null
        || (stockMove.getStatusSelect() != StockMoveRepository.STATUS_REALIZED
            && stockMove.getStatusSelect() != StockMoveRepository.STATUS_CANCELED)) {
      return;
    }
    Object[] statusAndDeliveryDate = findSavedStatusAndSupplierDeliveryDate(stockMove);
    if (statusAndDeliveryDate == null) {
      return;
    }
    Integer statusSelect = (Integer) statusAndDeliveryDate[0];
    LocalDate supplierDeliveryDate = (LocalDate) statusAndDeliveryDate[1];
    if (statusSelect != null
        && (statusSelect == StockMoveRepository.STATUS_REALIZED
            || statusSelect == StockMoveRepository.STATUS_CANCELED)
        && !Objects.equals(supplierDeliveryDate, stockMove.getSupplierDeliveryDate())) {
      throw new AxelorException(
          stockMove,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(StockExceptionMessage.STOCK_MOVE_SUPPLIER_DELIVERY_DATE_LOCKED));
    }
  }

  protected Object[] findSavedStatusAndSupplierDeliveryDate(StockMove stockMove) {
    try (EntityManager readEm = JPA.em().getEntityManagerFactory().createEntityManager()) {
      List<Object[]> statusAndDeliveryDateList =
          readEm
              .createQuery(
                  "SELECT sm.statusSelect, sm.supplierDeliveryDate FROM StockMove sm "
                      + "WHERE sm.id = :id",
                  Object[].class)
              .setParameter("id", stockMove.getId())
              .getResultList();
      return CollectionUtils.isEmpty(statusAndDeliveryDateList)
          ? null
          : statusAndDeliveryDateList.get(0);
    }
  }
}
