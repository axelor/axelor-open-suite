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
package com.axelor.apps.bankpayment.service.payment.paymentvoucher;

import com.axelor.apps.account.db.PaymentVoucher;
import com.axelor.apps.account.db.repo.PaymentVoucherRepository;
import com.axelor.apps.account.service.DepositSlipService;
import com.axelor.apps.account.service.payment.paymentvoucher.PaymentVoucherCancelServiceImpl;
import com.axelor.apps.bankpayment.db.BankOrder;
import com.axelor.apps.bankpayment.db.repo.BankOrderRepository;
import com.axelor.apps.bankpayment.service.bankorder.BankOrderCancelService;
import com.axelor.apps.base.AxelorException;
import com.axelor.inject.Beans;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import java.util.List;

public class PaymentVoucherCancelServiceBankPayImpl extends PaymentVoucherCancelServiceImpl
    implements PaymentVoucherBankPaymentCancelService {

  protected BankOrderCancelService bankOrderCancelService;

  @Inject
  public PaymentVoucherCancelServiceBankPayImpl(
      BankOrderCancelService bankOrderCancelService, DepositSlipService depositSlipService) {
    super(depositSlipService);
    this.bankOrderCancelService = bankOrderCancelService;
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public PaymentVoucher cancelPaymentVoucher(PaymentVoucher paymentVoucher) throws AxelorException {
    BankOrder bankOrder = paymentVoucher.getBankOrder();
    if (bankOrder != null && bankOrder.getStatusSelect() != BankOrderRepository.STATUS_CANCELED) {
      bankOrderCancelService.cancelBankOrder(bankOrder);
    }
    return super.cancelPaymentVoucher(paymentVoucher);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void cancelFromBankOrder(BankOrder bankOrder) throws AxelorException {
    List<PaymentVoucher> paymentVoucherToCancelList =
        Beans.get(PaymentVoucherRepository.class)
            .all()
            .filter("self.bankOrder = :bankOrder AND self.statusSelect != :statusSelect")
            .bind("bankOrder", bankOrder)
            .bind("statusSelect", PaymentVoucherRepository.STATUS_CANCELED)
            .fetch();

    for (PaymentVoucher paymentVoucher : paymentVoucherToCancelList) {
      super.cancelPaymentVoucher(paymentVoucher);
    }
  }
}
