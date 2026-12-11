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
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_03.LocalInstrument2Choice;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_03.ObjectFactory;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_03.PaymentTypeInformation19;
import com.google.inject.Inject;

/**
 * Generates the pain.001.001.03 file of a SEPA instant credit transfer (.sci, .sct.int and .sci.voi
 * file formats).
 */
public class BankOrderFile00100103SCIService extends BankOrderFile00100103Service {

  @Inject
  public BankOrderFile00100103SCIService(BankOrder bankOrder) {
    super(bankOrder);
  }

  /** An instant credit transfer adds the INST local instrument to the SEPA service level. */
  @Override
  protected PaymentTypeInformation19 createPaymentTypeInformation(ObjectFactory factory) {

    LocalInstrument2Choice lclInstrm = factory.createLocalInstrument2Choice();
    lclInstrm.setCd(BankOrderFile00100109SCIService.LOCAL_INSTRUMENT_INST);

    PaymentTypeInformation19 pmtTpInf = super.createPaymentTypeInformation(factory);
    pmtTpInf.setLclInstrm(lclInstrm);
    return pmtTpInf;
  }
}
