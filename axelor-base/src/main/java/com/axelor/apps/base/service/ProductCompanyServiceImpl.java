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
package com.axelor.apps.base.service;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Product;
import com.axelor.apps.base.db.ProductCompany;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.db.mapper.Mapper;
import com.axelor.i18n.I18n;
import com.axelor.meta.CallMethod;
import com.axelor.meta.db.MetaField;
import com.axelor.studio.db.AppBase;
import jakarta.inject.Inject;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;

public class ProductCompanyServiceImpl implements ProductCompanyService {

  @Inject protected AppBaseService appBaseService;

  @Override
  @CallMethod
  public Object get(Product originalProduct, String fieldName, Company company)
      throws AxelorException {
    Mapper mapper = Mapper.of(Product.class);
    Product product = findAppropriateProductCompany(originalProduct, fieldName, company);

    return mapper.get(product, fieldName);
  }

  @Override
  @CallMethod
  public void set(Product originalProduct, String fieldName, Object fieldValue, Company company)
      throws AxelorException {
    Mapper mapper = Mapper.of(Product.class);
    Product product = findAppropriateProductCompany(originalProduct, fieldName, company);

    mapper.set(product, fieldName, fieldValue);
    setHiddenProductCompany(originalProduct, fieldName, fieldValue, company);
  }

  @Override
  public Object getWithNoDefault(Product originalProduct, String fieldName, Company company)
      throws AxelorException {
    Mapper mapper = Mapper.of(Product.class);
    Product product =
        findAppropriateProductCompanyWithNoDefault(originalProduct, fieldName, company);

    if (product == null) {
      return null;
    }

    return mapper.get(product, fieldName);
  }

  /**
   * Finds the appropriate company-specific version of a product if searched field is overwritten by
   * company
   *
   * @param originalProduct
   * @param fieldName
   * @param company
   * @return
   * @throws AxelorException
   */
  protected Product findAppropriateProductCompany(
      Product originalProduct, String fieldName, Company company) throws AxelorException {
    checkProductAndFieldName(originalProduct, fieldName);

    if (!isCompanySpecificProductFields(fieldName)) {
      return originalProduct;
    }

    Product product = originalProduct;

    if (company != null && originalProduct.getProductCompanyList() != null) {
      for (ProductCompany productCompany : originalProduct.getProductCompanyList()) {
        if (company.equals(productCompany.getCompany())) {
          product = productCompany;
          break;
        }
      }
    }

    return product;
  }

  /**
   * Finds the appropriate ONLY company-specific version of a product if searched field is
   * overwritten by company
   *
   * @param originalProduct
   * @param fieldName
   * @param company
   * @return
   * @throws AxelorException
   */
  protected Product findAppropriateProductCompanyWithNoDefault(
      Product originalProduct, String fieldName, Company company) throws AxelorException {
    checkProductAndFieldName(originalProduct, fieldName);

    if (!isCompanySpecificProductFields(fieldName)) {
      return null;
    }

    Product product = null;

    if (company != null && originalProduct.getProductCompanyList() != null) {
      for (ProductCompany productCompany : originalProduct.getProductCompanyList()) {
        if (company.equals(productCompany.getCompany())) {
          product = productCompany;
          break;
        }
      }
    }

    return product;
  }

  protected void checkProductAndFieldName(Product originalProduct, String fieldName)
      throws AxelorException {
    if (originalProduct == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(BaseExceptionMessage.PRODUCT_COMPANY_NO_PRODUCT),
          fieldName);
    } else if (fieldName == null || fieldName.trim().equals("")) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(BaseExceptionMessage.PRODUCT_COMPANY_NO_FIELD),
          originalProduct.getFullName());
    }
  }

  @Override
  public boolean isCompanySpecificProductFields(String fieldName) {
    Set<MetaField> companySpecificFields = appBaseService.getEnabledCompanySpecificProductFields();

    return companySpecificFields.stream()
        .anyMatch(metaField -> metaField.getName().equals(fieldName));
  }

  /**
   * Keeps the company-specific value up to date while product companies are not shown, so it is
   * still correct once they are shown.
   */
  protected void setHiddenProductCompany(
      Product originalProduct, String fieldName, Object fieldValue, Company company) {
    AppBase appBase = appBaseService.getAppBase();
    Set<MetaField> companySpecificFields = appBase.getCompanySpecificProductFieldsSet();
    if (appBase.getShowProductCompanies()
        || company == null
        || CollectionUtils.isEmpty(originalProduct.getProductCompanyList())
        || CollectionUtils.isEmpty(companySpecificFields)
        || companySpecificFields.stream()
            .noneMatch(metaField -> metaField.getName().equals(fieldName))) {
      return;
    }

    Mapper mapper = Mapper.of(Product.class);
    originalProduct.getProductCompanyList().stream()
        .filter(productCompany -> company.equals(productCompany.getCompany()))
        .forEach(productCompany -> mapper.set(productCompany, fieldName, fieldValue));
  }
}
