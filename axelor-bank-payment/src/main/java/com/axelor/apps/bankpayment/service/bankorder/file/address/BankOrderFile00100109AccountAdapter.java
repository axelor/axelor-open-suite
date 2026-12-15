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
package com.axelor.apps.bankpayment.service.bankorder.file.address;

import com.axelor.apps.bankpayment.exception.BankPaymentExceptionMessage;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.AccountIdentification4Choice;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.AccountSchemeName1Choice;
import com.axelor.apps.bankpayment.xsd.sepa.pain_001_001_09.GenericAccountIdentification1;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Bank;
import com.axelor.apps.base.db.BankDetails;
import com.axelor.apps.base.db.repo.BankRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.i18n.I18n;
import com.google.common.base.Strings;

/**
 * Builds the account identification of a pain.001.001.09 file (SCT and XCT) from the identifier
 * type of the bank of the bank details. The compatibility between the bank details and the file
 * format is checked upstream.
 */
public final class BankOrderFile00100109AccountAdapter {

  public static final String SCHEME_NAME_BBAN = "BBAN";

  private BankOrderFile00100109AccountAdapter() {}

  /**
   * Creates the account identification of the given bank details.
   *
   * <ul>
   *   <li>IBAN bank, or no bank: {@code <IBAN>}, unchanged.
   *   <li>National bank: {@code <Othr><Id/><SchmeNm><Cd>BBAN</Cd></SchmeNm></Othr>}.
   *   <li>Other bank: {@code <Othr><Id/></Othr>}, without scheme name.
   * </ul>
   *
   * @param bankDetails the bank details of the account
   * @param bankOrderSeq the bank order reference, used in the error message
   * @return the account identification
   * @throws AxelorException if the identifier of a non IBAN account is empty
   */
  public static AccountIdentification4Choice createAccountIdentification(
      BankDetails bankDetails, String bankOrderSeq) throws AxelorException {

    AccountIdentification4Choice accountId = new AccountIdentification4Choice();
    Bank bank = bankDetails.getBank();
    int bankDetailsType =
        bank != null ? bank.getBankDetailsTypeSelect() : BankRepository.BANK_IDENTIFIER_TYPE_IBAN;

    switch (bankDetailsType) {
      case BankRepository.BANK_IDENTIFIER_TYPE_NATIONAL:
        accountId.setOthr(createOtherIdentification(bankDetails, bankOrderSeq, SCHEME_NAME_BBAN));
        break;

      case BankRepository.BANK_IDENTIFIER_TYPE_OTHER:
        accountId.setOthr(createOtherIdentification(bankDetails, bankOrderSeq, null));
        break;

      default:
        accountId.setIBAN(bankDetails.getIban());
        break;
    }

    return accountId;
  }

  private static GenericAccountIdentification1 createOtherIdentification(
      BankDetails bankDetails, String bankOrderSeq, String schemeNameCode) throws AxelorException {

    GenericAccountIdentification1 othr = new GenericAccountIdentification1();
    othr.setId(getIdentifier(bankDetails, bankOrderSeq));

    if (schemeNameCode != null) {
      AccountSchemeName1Choice schmeNm = new AccountSchemeName1Choice();
      schmeNm.setCd(schemeNameCode);
      othr.setSchmeNm(schmeNm);
    }

    return othr;
  }

  private static String getIdentifier(BankDetails bankDetails, String bankOrderSeq)
      throws AxelorException {

    String identifier =
        bankDetails.getIban() != null ? bankDetails.getIban().replaceAll("\\s", "") : null;

    if (Strings.isNullOrEmpty(identifier)) {
      throw new AxelorException(
          bankDetails,
          TraceBackRepository.CATEGORY_MISSING_FIELD,
          I18n.get(BankPaymentExceptionMessage.BANK_ORDER_BANK_DETAILS_EMPTY_IBAN),
          bankDetails.getOwnerName(),
          bankOrderSeq);
    }

    return identifier.length() > SepaCharacterHelper.MAX_LENGTH_ID
        ? identifier.substring(0, SepaCharacterHelper.MAX_LENGTH_ID)
        : identifier;
  }
}
