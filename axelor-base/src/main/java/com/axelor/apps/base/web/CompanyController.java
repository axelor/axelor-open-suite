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
package com.axelor.apps.base.web;

import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.apps.base.service.BankDetailsService;
import com.axelor.apps.base.service.CompanyService;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.axelor.utils.helpers.StringHtmlListBuilder;
import com.google.inject.Singleton;
import java.util.List;

@Singleton
public class CompanyController {

  /**
   * @see com.axelor.apps.base.service.CompanyService#checkMultiBanks
   * @param request
   * @param response
   */
  public void checkMultiBanks(ActionRequest request, ActionResponse response) {
    Company company = request.getContext().asType(Company.class);
    Beans.get(CompanyService.class).checkMultiBanks(company);
  }

  public void checkIbanValidity(ActionRequest request, ActionResponse response) {
    Company company = request.getContext().asType(Company.class);
    List<String> invalidIbanList =
        Beans.get(BankDetailsService.class).getInvalidIbanList(company.getBankDetailsList());
    if (!invalidIbanList.isEmpty()) {
      response.setError(
          String.format(
              I18n.get(BaseExceptionMessage.COMPANY_INVALID_IBAN),
              StringHtmlListBuilder.formatMessage(invalidIbanList)));
    }
  }
}
