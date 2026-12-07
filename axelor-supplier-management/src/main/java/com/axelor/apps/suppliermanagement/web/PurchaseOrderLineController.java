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
package com.axelor.apps.suppliermanagement.web;

import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.apps.purchase.db.PurchaseOrder;
import com.axelor.apps.purchase.db.PurchaseOrderLine;
import com.axelor.apps.purchase.db.repo.PurchaseOrderLineRepository;
import com.axelor.apps.suppliermanagement.db.PurchaseOrderSupplierLine;
import com.axelor.apps.suppliermanagement.service.PurchaseOrderSupplierLineService;
import com.axelor.apps.suppliermanagement.service.PurchaseOrderSupplierService;
import com.axelor.inject.Beans;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.axelor.rpc.Context;
import com.google.inject.Singleton;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
public class PurchaseOrderLineController {

  public void generateSuppliersRequests(ActionRequest request, ActionResponse response) {

    PurchaseOrderLine purchaseOrderLine =
        Beans.get(PurchaseOrderLineRepository.class)
            .find(request.getContext().asType(PurchaseOrderLine.class).getId());

    try {
      if (purchaseOrderLine.getPurchaseOrder() == null) {
        PurchaseOrder purchaseOrder = request.getContext().getParent().asType(PurchaseOrder.class);
        Beans.get(PurchaseOrderSupplierService.class)
            .generateSuppliersRequests(purchaseOrderLine, purchaseOrder);
      } else {
        Beans.get(PurchaseOrderSupplierService.class).generateSuppliersRequests(purchaseOrderLine);
      }
      response.setReload(true);
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  public void applyAcceptedSupplierLine(ActionRequest request, ActionResponse response) {
    try {
      PurchaseOrderLine purchaseOrderLine = request.getContext().asType(PurchaseOrderLine.class);
      PurchaseOrderSupplierLineService purchaseOrderSupplierLineService =
          Beans.get(PurchaseOrderSupplierLineService.class);

      PurchaseOrderSupplierLine purchaseOrderSupplierLine =
          purchaseOrderSupplierLineService.getNewlyAcceptedSupplierLine(
              purchaseOrderLine.getPurchaseOrderSupplierLineList(), getAcceptedAtById(request));
      if (purchaseOrderSupplierLine == null) {
        return;
      }

      Map<String, Object> values =
          purchaseOrderSupplierLineService.updatePurchaseOrderLine(
              purchaseOrderLine,
              getPurchaseOrder(request, purchaseOrderLine),
              purchaseOrderSupplierLine);
      values.forEach(response::setValue);
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  /**
   * The moment of the acceptance on screen of the supplier requests of the line, by id: the client
   * sends it with each request, in a field that is not a field of the model.
   */
  @SuppressWarnings("unchecked")
  protected Map<Long, Long> getAcceptedAtById(ActionRequest request) {
    Map<Long, Long> acceptedAtById = new HashMap<>();
    Object rawLines = request.getRawContext().get("purchaseOrderSupplierLineList");
    if (!(rawLines instanceof List)) {
      return acceptedAtById;
    }
    for (Map<String, Object> rawLine : (List<Map<String, Object>>) rawLines) {
      Object id = rawLine.get("id");
      Object acceptedAt = rawLine.get(PurchaseOrderSupplierLineService.ACCEPTED_AT_FIELD);
      if (id instanceof Number && acceptedAt instanceof Number) {
        acceptedAtById.put(((Number) id).longValue(), ((Number) acceptedAt).longValue());
      }
    }
    return acceptedAtById;
  }

  protected PurchaseOrder getPurchaseOrder(
      ActionRequest request, PurchaseOrderLine purchaseOrderLine) {
    Context parentContext = request.getContext().getParent();
    if (parentContext != null && parentContext.getContextClass() == PurchaseOrder.class) {
      return parentContext.asType(PurchaseOrder.class);
    }
    return purchaseOrderLine.getPurchaseOrder();
  }
}
