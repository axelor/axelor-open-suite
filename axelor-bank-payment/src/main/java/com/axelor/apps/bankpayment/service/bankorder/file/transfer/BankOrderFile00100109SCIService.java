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
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.BranchAndFinancialInstitutionIdentification6;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.LocalInstrument2Choice;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.ObjectFactory;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.PaymentTypeInformation26;
import com.axelor.apps.base.db.Bank;
import com.google.common.base.Strings;
import com.google.inject.Inject;

/**
 * Generates the pain.001.001.09 file of a SEPA instant credit transfer (.sci, .sct.int and .sci.voi
 * file formats).
 */
public class BankOrderFile00100109SCIService extends BankOrderFile00100109Service {

  protected static final String LOCAL_INSTRUMENT_INST = "INST";

  @Inject
  public BankOrderFile00100109SCIService(BankOrder bankOrder) {
    super(bankOrder);
  }

  /** An instant credit transfer adds the INST local instrument to the SEPA service level. */
  @Override
  protected PaymentTypeInformation26 createPaymentTypeInformation(ObjectFactory factory) {

    LocalInstrument2Choice lclInstrm = factory.createLocalInstrument2Choice();
    lclInstrm.setCd(LOCAL_INSTRUMENT_INST);

    PaymentTypeInformation26 pmtTpInf = super.createPaymentTypeInformation(factory);
    pmtTpInf.setLclInstrm(lclInstrm);
    return pmtTpInf;
  }

  /** For an instant credit transfer, the creditor agent is omitted when the BIC is unknown. */
  @Override
  protected BranchAndFinancialInstitutionIdentification6 createCreditorAgent(
      ObjectFactory factory, Bank bank) {

    if (bankOrderFileFormat.getIbanOnly()
        || bank == null
        || Strings.isNullOrEmpty(bank.getCode())) {
      return null;
    }
    return super.createCreditorAgent(factory, bank);
  }
}
