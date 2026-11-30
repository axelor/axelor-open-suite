/*
 * SPDX-FileCopyrightText: Axelor <https://axelor.com>
 * SPDX-License-Identifier: LicenseRef-Axelor-Commercial
 */
package com.axelor.apps.bankpayment.service.payment.paymentvoucher;

import com.axelor.apps.bankpayment.db.BankOrder;
import com.axelor.apps.base.AxelorException;

public interface PaymentVoucherBankPaymentCancelService {

  void cancelFromBankOrder(BankOrder bankOrder) throws AxelorException;
}
