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
package com.axelor.apps.suppliermanagement.service;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Blocking;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.repo.BlockingRepository;
import com.axelor.apps.base.db.repo.PriceListRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.BlockingService;
import com.axelor.apps.base.service.PartnerPriceListService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.purchase.db.PurchaseOrder;
import com.axelor.apps.purchase.db.PurchaseOrderLine;
import com.axelor.apps.purchase.db.SupplierCatalog;
import com.axelor.apps.purchase.db.repo.PurchaseOrderLineRepository;
import com.axelor.apps.purchase.db.repo.PurchaseOrderRepository;
import com.axelor.apps.purchase.service.PurchaseOrderLineService;
import com.axelor.apps.purchase.service.PurchaseOrderService;
import com.axelor.apps.purchase.service.SupplierCatalogService;
import com.axelor.apps.purchase.service.app.AppPurchaseService;
import com.axelor.apps.suppliermanagement.db.PurchaseOrderSupplierLine;
import com.axelor.apps.suppliermanagement.exceptions.SupplierManagementExceptionMessage;
import com.axelor.apps.supplychain.exception.SupplychainExceptionMessage;
import com.axelor.apps.supplychain.service.PurchaseOrderCreateSupplychainService;
import com.axelor.apps.supplychain.service.PurchaseOrderSupplychainService;
import com.axelor.auth.AuthUtils;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;
import java.lang.invoke.MethodHandles;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PurchaseOrderSupplierService {

  private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  protected PurchaseOrderSupplierLineService purchaseOrderSupplierLineService;
  protected PurchaseOrderSupplychainService purchaseOrderSupplychainService;
  protected PurchaseOrderCreateSupplychainService purchaseOrderCreateSupplychainService;
  protected PurchaseOrderService purchaseOrderService;
  protected PurchaseOrderLineService purchaseOrderLineService;
  protected PurchaseOrderRepository poRepo;
  protected SupplierCatalogService supplierCatalogService;
  protected AppBaseService appBaseService;
  protected PartnerPriceListService partnerPriceListService;

  @Inject
  public PurchaseOrderSupplierService(
      PurchaseOrderSupplierLineService purchaseOrderSupplierLineService,
      PurchaseOrderSupplychainService purchaseOrderSupplychainService,
      PurchaseOrderCreateSupplychainService purchaseOrderCreateSupplychainService,
      PurchaseOrderService purchaseOrderService,
      PurchaseOrderLineService purchaseOrderLineService,
      PurchaseOrderRepository poRepo,
      SupplierCatalogService supplierCatalogService,
      AppBaseService appBaseService,
      PartnerPriceListService partnerPriceListService) {
    this.purchaseOrderSupplierLineService = purchaseOrderSupplierLineService;
    this.purchaseOrderSupplychainService = purchaseOrderSupplychainService;
    this.purchaseOrderCreateSupplychainService = purchaseOrderCreateSupplychainService;
    this.purchaseOrderService = purchaseOrderService;
    this.purchaseOrderLineService = purchaseOrderLineService;
    this.poRepo = poRepo;
    this.supplierCatalogService = supplierCatalogService;
    this.appBaseService = appBaseService;
    this.partnerPriceListService = partnerPriceListService;
  }

  @Transactional(rollbackOn = {Exception.class})
  public void generateAllSuppliersRequests(PurchaseOrder purchaseOrder) throws AxelorException {

    for (PurchaseOrderLine purchaseOrderLine : purchaseOrder.getPurchaseOrderLineList()) {

      this.generateSuppliersRequests(purchaseOrderLine);
    }
    poRepo.save(purchaseOrder);
  }

  /**
   * Generate supplier requests for one PurchaseOrderLine. Make sure to only call this function when
   * you are sure the line passed as argument has a valid purchaseOrder. Else, use the
   * generateSuppliersRequests(PurchaseOrderLine purchaseOrderLine, PurchaseOrder purchaseOrder)
   * format below.
   *
   * @param purchaseOrderLine
   * @throws AxelorException
   */
  @Transactional(rollbackOn = {Exception.class})
  public void generateSuppliersRequests(PurchaseOrderLine purchaseOrderLine)
      throws AxelorException {
    this.generateSuppliersRequests(purchaseOrderLine, purchaseOrderLine.getPurchaseOrder());
  }

  @Transactional(rollbackOn = {Exception.class})
  public void generateSuppliersRequests(
      PurchaseOrderLine purchaseOrderLine, PurchaseOrder purchaseOrder) throws AxelorException {

    if (purchaseOrder == null) {
      return;
    }

    Product product = purchaseOrderLine.getProduct();
    Company company = purchaseOrder.getCompany();

    if (Beans.get(AppPurchaseService.class).getAppPurchase().getManageSupplierCatalog()
        && product != null
        && product.getSupplierCatalogList() != null) {

      for (SupplierCatalog supplierCatalog : product.getSupplierCatalogList()) {
        Partner supplierPartner = supplierCatalog.getSupplierPartner();
        Blocking blocking =
            Beans.get(BlockingService.class)
                .getBlocking(supplierPartner, company, BlockingRepository.PURCHASE_BLOCKING);
        if (blocking == null) {
          purchaseOrderLine.addPurchaseOrderSupplierLineListItem(
              purchaseOrderSupplierLineService.create(
                  supplierPartner,
                  supplierCatalogService.getPurchasePrice(supplierCatalog, company)));
        }
      }
    }

    Beans.get(PurchaseOrderLineRepository.class).save(purchaseOrderLine);
  }

  @Transactional(rollbackOn = {Exception.class})
  public void generateSuppliersPurchaseOrder(PurchaseOrder purchaseOrder) throws AxelorException {

    if (purchaseOrder.getPurchaseOrderLineList() == null) {
      return;
    }

    List<PurchaseOrderLine> purchaseOrderLineList =
        this.getPurchaseOrderLinesToOrder(purchaseOrder);

    if (purchaseOrderLineList.isEmpty()) {
      throw new AxelorException(
          purchaseOrder,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(SupplierManagementExceptionMessage.PURCHASE_ORDER_NO_LINE_TO_ORDER));
    }

    Map<Partner, List<PurchaseOrderLine>> purchaseOrderLinesBySupplierPartner =
        this.splitBySupplierPartner(purchaseOrderLineList);

    for (Partner supplierPartner : purchaseOrderLinesBySupplierPartner.keySet()) {

      this.createPurchaseOrder(
          supplierPartner, purchaseOrderLinesBySupplierPartner.get(supplierPartner), purchaseOrder);
    }

    poRepo.save(purchaseOrder);
  }

  /**
   * Returns the lines with an accepted supplier request that are not ordered yet. A line is ordered
   * when a supplier purchase order generated from this order (and not canceled) holds a line of the
   * same product (or product name) for its supplier; each generated line covers one initial line.
   */
  protected List<PurchaseOrderLine> getPurchaseOrderLinesToOrder(PurchaseOrder purchaseOrder) {
    Map<List<Object>, Long> orderedCountByKey =
        getGeneratedPurchaseOrderLines(purchaseOrder).stream()
            .collect(
                Collectors.groupingBy(
                    line -> getOrderedLineKey(line.getPurchaseOrder().getSupplierPartner(), line),
                    Collectors.counting()));

    List<PurchaseOrderLine> purchaseOrderLinesToOrder = new ArrayList<>();
    for (PurchaseOrderLine purchaseOrderLine : purchaseOrder.getPurchaseOrderLineList()) {
      if (purchaseOrderSupplierLineService.getAcceptedSupplierLine(purchaseOrderLine) == null) {
        continue;
      }
      List<Object> key =
          getOrderedLineKey(purchaseOrderLine.getSupplierPartner(), purchaseOrderLine);
      if (orderedCountByKey.getOrDefault(key, 0L) > 0) {
        orderedCountByKey.merge(key, -1L, Long::sum);
      } else {
        purchaseOrderLinesToOrder.add(purchaseOrderLine);
      }
    }
    return purchaseOrderLinesToOrder;
  }

  protected List<PurchaseOrderLine> getGeneratedPurchaseOrderLines(PurchaseOrder purchaseOrder) {
    return Beans.get(PurchaseOrderLineRepository.class)
        .all()
        .filter(
            "self.purchaseOrder.parentPurchaseOrder = :parentPurchaseOrder"
                + " AND self.purchaseOrder.statusSelect != :canceledStatus")
        .bind("parentPurchaseOrder", purchaseOrder)
        .bind("canceledStatus", PurchaseOrderRepository.STATUS_CANCELED)
        .fetch();
  }

  /** Supplier and product of a line, or its product name when the line has no product. */
  protected List<Object> getOrderedLineKey(
      Partner supplierPartner, PurchaseOrderLine purchaseOrderLine) {
    Product product = purchaseOrderLine.getProduct();
    return Arrays.asList(
        supplierPartner != null ? supplierPartner.getId() : null,
        product != null ? product.getId() : purchaseOrderLine.getProductName());
  }

  public Map<Partner, List<PurchaseOrderLine>> splitBySupplierPartner(
      List<PurchaseOrderLine> purchaseOrderLineList) throws AxelorException {

    Map<Partner, List<PurchaseOrderLine>> purchaseOrderLinesBySupplierPartner = new HashMap<>();

    for (PurchaseOrderLine purchaseOrderLine : purchaseOrderLineList) {

      Partner supplierPartner = purchaseOrderLine.getSupplierPartner();

      if (supplierPartner == null) {
        throw new AxelorException(
            purchaseOrderLine,
            TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
            I18n.get(SupplychainExceptionMessage.SO_PURCHASE_1),
            purchaseOrderLine.getProductName());
      }

      if (!purchaseOrderLinesBySupplierPartner.containsKey(supplierPartner)) {
        purchaseOrderLinesBySupplierPartner.put(
            supplierPartner, new ArrayList<PurchaseOrderLine>());
      }

      purchaseOrderLinesBySupplierPartner.get(supplierPartner).add(purchaseOrderLine);
    }

    return purchaseOrderLinesBySupplierPartner;
  }

  @Transactional(rollbackOn = {Exception.class})
  public void createPurchaseOrder(
      Partner supplierPartner,
      List<PurchaseOrderLine> purchaseOrderLineList,
      PurchaseOrder parentPurchaseOrder)
      throws AxelorException {

    LOG.debug(
        "Creation of a purchase order from : {} and the supplier : {}",
        parentPurchaseOrder.getPurchaseOrderSeq(),
        supplierPartner.getFullName());

    PurchaseOrder purchaseOrder =
        purchaseOrderCreateSupplychainService.createPurchaseOrder(
            AuthUtils.getUser(),
            parentPurchaseOrder.getCompany(),
            null,
            supplierPartner.getCurrency(),
            null,
            parentPurchaseOrder.getPurchaseOrderSeq(),
            parentPurchaseOrder.getExternalReference(),
            purchaseOrderSupplychainService.getStockLocation(
                supplierPartner, parentPurchaseOrder.getCompany()),
            appBaseService.getTodayDate(parentPurchaseOrder.getCompany()),
            partnerPriceListService.getDefaultPriceList(
                supplierPartner, PriceListRepository.TYPE_PURCHASE),
            supplierPartner,
            parentPurchaseOrder.getTradingName());

    purchaseOrder.setParentPurchaseOrder(parentPurchaseOrder);

    for (PurchaseOrderLine purchaseOrderLine : purchaseOrderLineList) {

      purchaseOrder.addPurchaseOrderLineListItem(
          this.createPurchaseOrderLine(purchaseOrder, purchaseOrderLine));
    }

    purchaseOrderService.computePurchaseOrder(purchaseOrder);

    purchaseOrder.setStatusSelect(PurchaseOrderRepository.STATUS_REQUESTED);
    purchaseOrder.setReceiptState(PurchaseOrderRepository.STATE_NOT_RECEIVED);

    poRepo.save(purchaseOrder);
  }

  public PurchaseOrderLine createPurchaseOrderLine(
      PurchaseOrder purchaseOrder, PurchaseOrderLine purchaseOrderLine) throws AxelorException {

    LOG.debug(
        "Creation of a purchase order line for the product : {}",
        purchaseOrderLine.getProductName());

    PurchaseOrderSupplierLine acceptedSupplierLine =
        purchaseOrderSupplierLineService.getAcceptedSupplierLine(purchaseOrderLine);

    PurchaseOrderLine supplierPurchaseOrderLine =
        purchaseOrderLineService.createPurchaseOrderLine(
            purchaseOrder,
            purchaseOrderLine.getProduct(),
            acceptedSupplierLine != null ? null : purchaseOrderLine.getProductName(),
            purchaseOrderLine.getDescription(),
            computeSupplierPurchaseOrderLineQty(purchaseOrderLine, acceptedSupplierLine),
            purchaseOrderLine.getUnit());

    if (acceptedSupplierLine != null) {
      if (acceptedSupplierLine.getEstimatedDelivDate() != null) {
        supplierPurchaseOrderLine.setEstimatedReceiptDate(
            acceptedSupplierLine.getEstimatedDelivDate());
      }
      purchaseOrderSupplierLineService.applySupplierPrice(
          supplierPurchaseOrderLine, purchaseOrder, acceptedSupplierLine.getPrice());
    }

    return supplierPurchaseOrderLine;
  }

  protected BigDecimal computeSupplierPurchaseOrderLineQty(
      PurchaseOrderLine purchaseOrderLine, PurchaseOrderSupplierLine acceptedSupplierLine) {
    BigDecimal qty = purchaseOrderLine.getQty();
    if (acceptedSupplierLine != null && acceptedSupplierLine.getAvailableQty().signum() > 0) {
      return qty.min(acceptedSupplierLine.getAvailableQty());
    }
    return qty;
  }
}
