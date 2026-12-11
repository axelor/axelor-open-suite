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
package com.axelor.apps.bankpayment.service.bankorder.file.transfer;

import com.axelor.apps.bankpayment.db.BankOrder;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.CategoryPurpose1Choice;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.ObjectFactory;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.PaymentTypeInformation26;
import com.google.inject.Inject;

/** Generates the pain.001.001.09 file of a national treasury transfer (ICT). */
public class BankOrderFile00100109ICTService extends BankOrderFile00100109Service {

  protected static final String CATEGORY_PURPOSE_TREASURY = "TREA";

  @Inject
  public BankOrderFile00100109ICTService(BankOrder bankOrder) {
    super(bankOrder);
  }

  /** A treasury transfer has the TREA category purpose and no SEPA service level. */
  @Override
  protected PaymentTypeInformation26 createPaymentTypeInformation(ObjectFactory factory) {

    CategoryPurpose1Choice ctgyPurp = factory.createCategoryPurpose1Choice();
    ctgyPurp.setCd(CATEGORY_PURPOSE_TREASURY);

    PaymentTypeInformation26 pmtTpInf = factory.createPaymentTypeInformation26();
    pmtTpInf.setCtgyPurp(ctgyPurp);
    return pmtTpInf;
  }
}
