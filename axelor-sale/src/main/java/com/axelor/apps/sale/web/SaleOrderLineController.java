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
package com.axelor.apps.sale.web;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.Pricing;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.repo.PricingRepository;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.exception.ErrorException;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.apps.base.service.pricing.PricingService;
import com.axelor.apps.sale.db.CustomerCatalog;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.axelor.apps.sale.db.repo.SaleOrderLineRepository;
import com.axelor.apps.sale.exception.CommercialBomAndBillOfMaterialException;
import com.axelor.apps.sale.exception.SaleExceptionMessage;
import com.axelor.apps.sale.service.MarginComputeService;
import com.axelor.apps.sale.service.cart.CartProductService;
import com.axelor.apps.sale.service.configurator.ConfiguratorCheckService;
import com.axelor.apps.sale.service.configurator.ConfiguratorSaleOrderDuplicateService;
import com.axelor.apps.sale.service.observer.SaleOrderLineFireService;
import com.axelor.apps.sale.service.saleorder.pricing.SaleOrderLinePricingService;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineCheckService;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineContextHelper;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineMultipleQtyService;
import com.axelor.apps.sale.service.saleorderline.SaleOrderLineOnChangeService;
import com.axelor.apps.sale.service.saleorderline.creation.SaleOrderLineInitValueService;
import com.axelor.apps.sale.service.saleorderline.product.SaleOrderLineComplementaryProductService;
import com.axelor.apps.sale.service.saleorderline.product.SaleOrderLineCustomerCatalogService;
import com.axelor.apps.sale.service.saleorderline.product.SaleOrderLineProductService;
import com.axelor.apps.sale.service.saleorderline.subline.SaleOrderLineCommercialBomService;
import com.axelor.apps.sale.service.saleorderline.view.SaleOrderLineDomainService;
import com.axelor.apps.sale.service.saleorderline.view.SaleOrderLineDummyService;
import com.axelor.apps.sale.service.saleorderline.view.SaleOrderLineViewService;
import com.axelor.apps.sale.translation.ITranslation;
import com.axelor.common.StringUtils;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.axelor.rpc.Context;
import jakarta.inject.Singleton;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Singleton
public class SaleOrderLineController {

  public void onNew(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    Context parentContext = context.getParent();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    SaleOrderLine parentSol = null;
    if (parentContext != null && parentContext.getContextClass().equals(SaleOrderLine.class)) {
      parentSol = parentContext.asType(SaleOrderLine.class);
    }

    response.setAttrs(
        Beans.get(SaleOrderLineFireService.class).getOnNewAttrs(saleOrderLine, saleOrder));

    Map<String, Object> saleOrderLineMap = new HashMap<>();
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineDummyService.class).getOnNewDummies(saleOrderLine, saleOrder));
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineInitValueService.class)
            .onNewInitValues(saleOrder, saleOrderLine, parentSol));
    response.setValues(saleOrderLineMap);
  }

  public void onLoad(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    response.setAttrs(
        Beans.get(SaleOrderLineFireService.class).getOnLoadAttrs(saleOrderLine, saleOrder));

    Map<String, Object> saleOrderLineMap = new HashMap<>();
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineDummyService.class).getOnLoadDummies(saleOrderLine, saleOrder));
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineInitValueService.class).onLoadInitValues(saleOrder, saleOrderLine));
    response.setValues(saleOrderLineMap);
  }

  public void onNewEditable(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    Context parentContext = context.getParent();
    SaleOrderLine parentSol = null;
    if (parentContext != null && parentContext.getContextClass().equals(SaleOrderLine.class)) {
      parentSol = parentContext.asType(SaleOrderLine.class);
      String parentMsg = Beans.get(SaleOrderLineCheckService.class).checkParentLineType(parentSol);
      if (StringUtils.notEmpty(parentMsg)) {
        response.setInfo(parentMsg);
      }
    }
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    SaleOrderLineViewService saleOrderLineViewService = Beans.get(SaleOrderLineViewService.class);
    Map<String, Map<String, Object>> attrs = saleOrderLineViewService.focusProduct();
    attrs.putAll(
        saleOrderLineViewService.getDiscountReadonlyAttrs(saleOrderLine, saleOrder, parentSol));
    response.setAttrs(attrs);

    Map<String, Object> saleOrderLineMap = new HashMap<>();
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineDummyService.class)
            .getOnNewEditableDummies(saleOrderLine, saleOrder, parentSol));
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineInitValueService.class)
            .onNewEditableInitValues(saleOrder, saleOrderLine, parentSol));
    response.setValues(saleOrderLineMap);
  }

  public void computeSubMargin(ActionRequest request, ActionResponse response)
      throws AxelorException {

    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, BigDecimal> map =
        Beans.get(MarginComputeService.class)
            .getComputedMarginInfo(saleOrder, saleOrderLine, saleOrderLine.getExTaxTotal());

    response.setValues(map);
  }

  /**
   * Called by the sale order line form. Update all fields when the product is changed.
   *
   * @param request
   * @param response
   */
  public void getProductInformation(ActionRequest request, ActionResponse response) {
    try {
      Context context = request.getContext();
      SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
      fillProductInformation(context, saleOrderLine, response);
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  /**
   * Called by the sale order line form. Search the typed customer reference in the catalog of the
   * customer of the sale order, then fill the product and update all fields as on product change.
   *
   * @param request
   * @param response
   */
  public void customerProductCodeOnChange(ActionRequest request, ActionResponse response) {
    try {
      Context context = request.getContext();
      // The customer product code is computed from the customer catalog: read the typed value
      String productCustomerCode = (String) request.getRawContext().get("customerProductCode");
      SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
      SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
      CustomerCatalog currentCustomerCatalog = saleOrderLine.getCustomerCatalog();

      if (StringUtils.isBlank(productCustomerCode)) {
        response.setValue("customerCatalog", null);
        return;
      }

      Partner customerPartner = saleOrder != null ? saleOrder.getClientPartner() : null;
      CustomerCatalog customerCatalog =
          Beans.get(SaleOrderLineCustomerCatalogService.class)
              .getCustomerCatalog(productCustomerCode, customerPartner);
      if (customerCatalog == null) {
        response.setValue(
            "customerProductCode",
            currentCustomerCatalog != null
                ? currentCustomerCatalog.getProductCustomerCode()
                : null);
        response.setInfo(
            String.format(
                I18n.get(SaleExceptionMessage.SALE_ORDER_LINE_CUSTOMER_CATALOG_NOT_FOUND),
                productCustomerCode,
                customerPartner != null ? customerPartner.getFullName() : ""));
        return;
      }

      saleOrderLine.setCustomerCatalog(customerCatalog);
      if (Objects.equals(customerCatalog.getProduct(), saleOrderLine.getProduct())) {
        response.setValue("customerCatalog", customerCatalog);
        response.setValue("customerProductCode", customerCatalog.getProductCustomerCode());
        return;
      }
      saleOrderLine.setProduct(customerCatalog.getProduct());
      fillProductInformation(context, saleOrderLine, response);
      response.setValue("product", saleOrderLine.getProduct());
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  protected void fillProductInformation(
      Context context, SaleOrderLine saleOrderLine, ActionResponse response) {
    PricingService pricingService = Beans.get(PricingService.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    SaleOrderLineProductService saleOrderLineProductService =
        Beans.get(SaleOrderLineProductService.class);

    try {
      Map<String, Object> saleOrderLineMap =
          Beans.get(SaleOrderLineCommercialBomService.class)
              .computeLineAndSubLinesFromProduct(saleOrder, saleOrderLine);
      saleOrderLineMap.putAll(
          Beans.get(SaleOrderLineDummyService.class)
              .getOnProductChangeDummies(saleOrderLine, saleOrder));
      response.setAttrs(
          Beans.get(SaleOrderLineViewService.class)
              .getProductOnChangeAttrs(saleOrderLine, saleOrder));

      try {
        Beans.get(SaleOrderLineCheckService.class).productOnChangeCheck(saleOrderLine, saleOrder);
      } catch (AxelorException e) {
        // this is just a warning, displaying it in alert popup
        response.setAlert(e.getMessage());
      }

      if (Beans.get(AppBaseService.class).getAppBase().getEnablePricingScale()) {
        Optional<Pricing> defaultPricing =
            pricingService.getRandomPricing(
                saleOrder.getCompany(),
                saleOrderLine,
                null,
                PricingRepository.PRICING_TYPE_SELECT_SALE_PRICING);

        if (defaultPricing.isPresent()
            && !Beans.get(SaleOrderLinePricingService.class)
                .hasPricingLine(saleOrderLine, saleOrder)) {
          response.setInfo(
              String.format(
                  I18n.get(SaleExceptionMessage.SALE_ORDER_LINE_PRICING_NOT_APPLIED),
                  defaultPricing.get().getName()));
        }
      }
      response.setValues(saleOrderLineMap);
    } catch (Exception e) {
      response.setValues(saleOrderLineProductService.resetProductInformation(saleOrderLine));
      if (isCommercialBomAndBillOfMaterialConflict(e)) {
        saleOrderLine.setProduct(null);
        response.setValue("product", null);
      }
      response.setValue("customerCatalog", saleOrderLine.getCustomerCatalog());
      response.setValue("customerProductCode", saleOrderLine.getCustomerProductCode());
      TraceBackService.trace(response, e);
    }
  }

  /**
   * The product observers wrap their exceptions in an ObserverBaseException: look at the causes.
   */
  protected boolean isCommercialBomAndBillOfMaterialConflict(Throwable throwable) {
    for (Throwable t = throwable; t != null; t = t.getCause()) {
      if (t instanceof CommercialBomAndBillOfMaterialException) {
        return true;
      }
    }
    return false;
  }

  /**
   * Update the ex. tax unit price of an invoice line from its in. tax unit price.
   *
   * @param request
   * @param response
   */
  public void updatePrice(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, Object> saleOrderLineMap =
        Beans.get(SaleOrderLineOnChangeService.class).inTaxPriceOnChange(saleOrderLine, saleOrder);
    response.setAttrs(
        Beans.get(SaleOrderLineViewService.class).hidePriceDiscounted(saleOrder, saleOrderLine));
    response.setValues(saleOrderLineMap);
  }

  /**
   * Update the in. tax unit price of an invoice line from its ex. tax unit price.
   *
   * @param request
   * @param response
   */
  public void updateInTaxPrice(ActionRequest request, ActionResponse response)
      throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, Object> saleOrderLineMap =
        Beans.get(SaleOrderLineOnChangeService.class).priceOnChange(saleOrderLine, saleOrder);
    response.setAttrs(
        Beans.get(SaleOrderLineViewService.class).hidePriceDiscounted(saleOrder, saleOrderLine));
    response.setValues(saleOrderLineMap);
  }

  public void typeSelectOnChange(ActionRequest request, ActionResponse response) {
    SaleOrderLine saleOrderLine = request.getContext().asType(SaleOrderLine.class);
    response.setValues(
        Beans.get(SaleOrderLineOnChangeService.class).typeSelectOnChange(saleOrderLine));
  }

  /**
   * Called from sale order line form view, on product selection. Call {@link
   * com.axelor.apps.sale.service.saleorder.SaleOrderLineDomainService#computeProductDomain(SaleOrderLine,
   * SaleOrder)}.
   *
   * @param request
   * @param response
   */
  public void computeProductDomain(ActionRequest request, ActionResponse response) {
    try {
      Context context = request.getContext();
      SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
      var isSubLine =
          Optional.ofNullable(request.getContext())
              .map(Context::getParent)
              .map(parentContext -> parentContext.getContextClass().equals(SaleOrderLine.class))
              .orElse(false);
      SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
      response.setAttr(
          "product",
          "domain",
          Beans.get(SaleOrderLineDomainService.class)
              .computeProductDomain(saleOrderLine, saleOrder, isSubLine));
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  public void computePricingScale(ActionRequest request, ActionResponse response) {
    try {
      Context context = request.getContext();
      SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
      SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
      Beans.get(SaleOrderLinePricingService.class).computePricingScale(saleOrderLine, saleOrder);

      response.setValues(saleOrderLine);

    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  @ErrorException
  public void qtyOnChange(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    Context parentContext = context.getParent();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    SaleOrderLine parentSol = null;
    if (parentContext != null && parentContext.getContextClass().equals(SaleOrderLine.class)) {
      parentSol = parentContext.asType(SaleOrderLine.class);
    }

    Map<String, Object> saleOrderLineMap = new HashMap<>();
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineOnChangeService.class)
            .qtyOnChange(saleOrderLine, saleOrder, parentSol));
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineDummyService.class).checkMultipleQty(saleOrderLine));
    response.setAttrs(
        Beans.get(SaleOrderLineViewService.class).getQtyOnChangeAttrs(saleOrderLine, saleOrder));

    try {
      Beans.get(SaleOrderLineCheckService.class).qtyOnChangeCheck(saleOrderLine, saleOrder);
    } catch (AxelorException e) {
      // this is just a warning, displaying it in alert popup
      response.setAlert(e.getMessage());
    }
    String notifyMessage =
        Beans.get(SaleOrderLineMultipleQtyService.class).getMultipleQtyErrorMessage(saleOrderLine);
    if (StringUtils.notEmpty(notifyMessage)) {
      response.setNotify(notifyMessage);
    }

    response.setValues(saleOrderLineMap);
  }

  public void taxLineOnChange(ActionRequest request, ActionResponse response)
      throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, Object> saleOrderLineMap =
        Beans.get(SaleOrderLineOnChangeService.class).taxLineOnChange(saleOrderLine, saleOrder);
    response.setValues(saleOrderLineMap);
  }

  public void discountTypeSelectOnChange(ActionRequest request, ActionResponse response)
      throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, Object> saleOrderLineMap = new HashMap<>();
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineOnChangeService.class).compute(saleOrderLine, saleOrder));
    saleOrderLineMap.putAll(
        Beans.get(SaleOrderLineDummyService.class)
            .getOnDiscountTypeChangeDummies(saleOrderLine, saleOrder));
    response.setAttrs(
        Beans.get(SaleOrderLineViewService.class)
            .getDiscountTypeSelectOnChangeAttrs(saleOrderLine, saleOrder));
    response.setValues(saleOrderLineMap);
  }

  public void discountAmountOnChange(ActionRequest request, ActionResponse response)
      throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    Map<String, Object> saleOrderLineMap =
        Beans.get(SaleOrderLineOnChangeService.class).compute(saleOrderLine, saleOrder);
    response.setAttrs(
        Beans.get(SaleOrderLineViewService.class).hidePriceDiscounted(saleOrder, saleOrderLine));
    response.setValues(saleOrderLineMap);
  }

  public void selectedComplementaryProductListOnChange(
      ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    response.setValues(
        Beans.get(SaleOrderLineComplementaryProductService.class)
            .setIsComplementaryProductsUnhandledYet(saleOrderLine));
  }

  public void setScaleForPriceAndQty(ActionRequest request, ActionResponse response) {
    response.setAttrs(Beans.get(SaleOrderLineViewService.class).getPriceAndQtyScale());
  }

  public void unitOnChange(ActionRequest request, ActionResponse response) throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine = context.asType(SaleOrderLine.class);
    SaleOrder saleOrder = SaleOrderLineContextHelper.getSaleOrder(context, saleOrderLine);
    try {
      Beans.get(SaleOrderLineCheckService.class).unitOnChangeCheck(saleOrderLine, saleOrder);
    } catch (AxelorException e) {
      // this is just a warning, displaying it in alert popup
      response.setAlert(e.getMessage());
    }
  }

  public void addToCart(ActionRequest request, ActionResponse response) {
    try {
      SaleOrderLine saleOrderLine = request.getContext().asType(SaleOrderLine.class);
      Product product = saleOrderLine.getProduct();
      Beans.get(CartProductService.class).addToCart(product);
      response.setNotify(
          String.format(I18n.get(SaleExceptionMessage.PRODUCT_ADDED_TO_CART), product.getName()));
    } catch (Exception e) {
      TraceBackService.trace(response, e);
    }
  }

  public void configuratorDuplicateSaleOrderLine(ActionRequest request, ActionResponse response)
      throws AxelorException {
    Context context = request.getContext();
    SaleOrderLine saleOrderLine =
        Optional.ofNullable(context.asType(SaleOrderLine.class))
            .map(solCtx -> Beans.get(SaleOrderLineRepository.class).find(solCtx.getId()))
            .orElse(null);

    try {
      if (saleOrderLine != null) {
        Beans.get(ConfiguratorSaleOrderDuplicateService.class)
            .duplicateSaleOrderLine(saleOrderLine);
        response.setReload(true);
      }
    } catch (Exception e) {
      TraceBackService.trace(e);
      var sol = Beans.get(SaleOrderLineRepository.class).find(saleOrderLine.getId());
      Beans.get(ConfiguratorSaleOrderDuplicateService.class)
          .simpleDuplicate(sol, sol.getSaleOrder());
      response.setInfo(I18n.get(SaleExceptionMessage.ERROR_DURING_DUPLICATION_SALE_ORDER_LINE));
      response.setReload(true);
    }
  }

  @ErrorException
  public void checkDuplicationSaleOrderLine(ActionRequest request, ActionResponse response)
      throws AxelorException {
    SaleOrderLine saleOrderLine = request.getContext().asType(SaleOrderLine.class);

    Beans.get(ConfiguratorCheckService.class)
        .checkConfiguratorActivated(saleOrderLine.getConfigurator());

    if (saleOrderLine.getConfigurator() != null
        && Beans.get(ConfiguratorCheckService.class)
            .isConfiguratorVersionDifferent(saleOrderLine.getConfigurator())) {
      response.setAlert(I18n.get(ITranslation.CONFIGURATOR_VERSION_IS_DIFFERENT));
    }
  }

  @ErrorException
  public void checkEditConfiguratorSaleOrderLine(ActionRequest request, ActionResponse response)
      throws AxelorException {
    SaleOrderLine saleOrderLine = request.getContext().asType(SaleOrderLine.class);
    ConfiguratorCheckService configuratorCheckService = Beans.get(ConfiguratorCheckService.class);

    configuratorCheckService.checkConfiguratorActivated(saleOrderLine.getConfigurator());
    configuratorCheckService.checkConfiguratorEditionEnabled();

    if (configuratorCheckService.isConfiguratorVersionDifferent(saleOrderLine.getConfigurator())) {
      response.setError(I18n.get(SaleExceptionMessage.CONFIGURATOR_VERSION_IS_DIFFERENT));
    }
  }

  public void setSubTotalCostPriceManually(ActionRequest request, ActionResponse response) {
    SaleOrderLine saleOrderLine = request.getContext().asType(SaleOrderLine.class);
    response.setValues(
        Beans.get(SaleOrderLineProductService.class).setSubTotalCostPriceManually(saleOrderLine));
  }
}
