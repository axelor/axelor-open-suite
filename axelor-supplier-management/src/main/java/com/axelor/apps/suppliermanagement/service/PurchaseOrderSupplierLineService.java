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
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.repo.BlockingRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.BlockingService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.tax.TaxService;
import com.axelor.apps.purchase.db.PurchaseOrder;
import com.axelor.apps.purchase.db.PurchaseOrderLine;
import com.axelor.apps.purchase.exception.PurchaseExceptionMessage;
import com.axelor.apps.purchase.service.PurchaseOrderLineService;
import com.axelor.apps.purchase.service.PurchaseOrderService;
import com.axelor.apps.suppliermanagement.db.PurchaseOrderSupplierLine;
import com.axelor.apps.suppliermanagement.db.repo.PurchaseOrderSupplierLineRepository;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.collections.CollectionUtils;

public class PurchaseOrderSupplierLineService {

  /**
   * Transient field of the supplier request form ($acceptedAt), set when the request is accepted on
   * screen. The client sends it back, without the $ prefix, with the lines of the purchase order
   * line.
   */
  public static final String ACCEPTED_AT_FIELD = "acceptedAt";

  @Inject PurchaseOrderSupplierLineRepository poSupplierLineRepo;
  @Inject PurchaseOrderLineService purchaseOrderLineService;
  @Inject TaxService taxService;
  @Inject AppBaseService appBaseService;
  @Inject PurchaseOrderService purchaseOrderService;

  @Transactional(rollbackOn = {Exception.class})
  public void accept(PurchaseOrderSupplierLine purchaseOrderSupplierLine) throws AxelorException {

    PurchaseOrderLine purchaseOrderLine = purchaseOrderSupplierLine.getPurchaseOrderLine();

    checkSupplierBlocked(
        purchaseOrderSupplierLine.getSupplierPartner(),
        purchaseOrderLine.getPurchaseOrder().getCompany());
    updatePurchaseOrderLine(
        purchaseOrderLine, purchaseOrderLine.getPurchaseOrder(), purchaseOrderSupplierLine);

    purchaseOrderSupplierLine.setStateSelect(PurchaseOrderSupplierLineRepository.STATE_ACCEPTED);
    purchaseOrderService.computePurchaseOrder(purchaseOrderLine.getPurchaseOrder());

    poSupplierLineRepo.save(purchaseOrderSupplierLine);
  }

  public void checkSupplierBlocked(Partner supplierPartner, Company company)
      throws AxelorException {
    if (Beans.get(BlockingService.class)
            .getBlocking(supplierPartner, company, BlockingRepository.PURCHASE_BLOCKING)
        != null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(PurchaseExceptionMessage.SUPPLIER_BLOCKED),
          supplierPartner);
    }
  }

  /**
   * Applies the supplier request (receipt date, supplier, price) to the purchase order line and
   * recomputes the line, exactly as the acceptance does in database.
   *
   * @return all the values of the line modified, to send them to the client when the acceptance is
   *     only applied on screen.
   */
  public Map<String, Object> updatePurchaseOrderLine(
      PurchaseOrderLine purchaseOrderLine,
      PurchaseOrder purchaseOrder,
      PurchaseOrderSupplierLine purchaseOrderSupplierLine)
      throws AxelorException {
    purchaseOrderLine.setEstimatedReceiptDate(purchaseOrderSupplierLine.getEstimatedDelivDate());
    purchaseOrderLine.setSupplierPartner(purchaseOrderSupplierLine.getSupplierPartner());

    setSupplierPrice(purchaseOrderLine, purchaseOrderSupplierLine.getPrice());

    Map<String, Object> values = new HashMap<>();
    values.put("price", purchaseOrderLine.getPrice());
    values.put("inTaxPrice", purchaseOrderLine.getInTaxPrice());
    values.putAll(purchaseOrderLineService.compute(purchaseOrderLine, purchaseOrder));
    values.put("estimatedReceiptDate", purchaseOrderLine.getEstimatedReceiptDate());
    values.put("supplierPartner", purchaseOrderLine.getSupplierPartner());
    return values;
  }

  /**
   * Returns the supplier line accepted on screen (from the purchase order line form) but not yet
   * saved as accepted in database. When several lines were accepted in the same session, the last
   * accepted wins, as when they are accepted one after the other from the menu.
   *
   * @param acceptedAtById the moment of the acceptance on screen of the lines, by id
   */
  public PurchaseOrderSupplierLine getNewlyAcceptedSupplierLine(
      List<PurchaseOrderSupplierLine> purchaseOrderSupplierLineList,
      Map<Long, Long> acceptedAtById) {
    if (CollectionUtils.isEmpty(purchaseOrderSupplierLineList)) {
      return null;
    }
    return purchaseOrderSupplierLineList.stream()
        .filter(
            line ->
                line.getStateSelect() == PurchaseOrderSupplierLineRepository.STATE_ACCEPTED
                    && (line.getId() == null
                        || poSupplierLineRepo.find(line.getId()).getStateSelect()
                            != PurchaseOrderSupplierLineRepository.STATE_ACCEPTED))
        .max(Comparator.comparingLong(line -> acceptedAtById.getOrDefault(line.getId(), 0L)))
        .orElse(null);
  }

  public PurchaseOrderSupplierLine create(Partner supplierPartner, BigDecimal price) {

    return new PurchaseOrderSupplierLine(
        price, PurchaseOrderSupplierLineRepository.STATE_REQUESTED, supplierPartner);
  }

  public void applySupplierPrice(
      PurchaseOrderLine purchaseOrderLine, PurchaseOrder purchaseOrder, BigDecimal price)
      throws AxelorException {
    setSupplierPrice(purchaseOrderLine, price);
    purchaseOrderLineService.compute(purchaseOrderLine, purchaseOrder);
  }

  protected void setSupplierPrice(PurchaseOrderLine purchaseOrderLine, BigDecimal price) {
    purchaseOrderLine.setPrice(price);
    purchaseOrderLine.setInTaxPrice(
        taxService.convertUnitPrice(
            false,
            purchaseOrderLine.getTaxLineSet(),
            price,
            appBaseService.getNbDecimalDigitForUnitPrice()));
  }

  public PurchaseOrderSupplierLine getAcceptedSupplierLine(PurchaseOrderLine purchaseOrderLine) {
    if (CollectionUtils.isEmpty(purchaseOrderLine.getPurchaseOrderSupplierLineList())) {
      return null;
    }
    return purchaseOrderLine.getPurchaseOrderSupplierLineList().stream()
        .filter(
            supplierLine ->
                supplierLine.getStateSelect() == PurchaseOrderSupplierLineRepository.STATE_ACCEPTED
                    && Objects.equals(
                        supplierLine.getSupplierPartner(), purchaseOrderLine.getSupplierPartner()))
        .findFirst()
        .orElse(null);
  }
}
