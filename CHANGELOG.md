## [9.2.5] (2026-12-18)

### Fixes
#### Base

* Upgrade to AOP 8.2.8
* Unit conversion: fixed new, changed or deleted unit conversions being ignored for up to 10 minutes.
* Team: fixed the follow and the team menu entry not removed when the last member or a follower is removed from the team form.
* Partner: fixed contacts coming back in the contact list of a company changed to an individual, and an occasional error when removing a contact from a company.
* Address: fixed address field titles shown in English for a French user on a database without demo data.
* User import: kept already hashed passwords instead of hashing them again.
* Dashboard: fixed an error when opening the recent contacts and recently created partners dashlets.
* Currency conversion: fixed the ECB rate update stopping for every currency when one currency could not be retrieved.
* Sequence: fixed script prefix and suffix options missing on expense and fixed asset sequences, and refused on sequences with a yearly or monthly reset.

#### Account

* Analytic accounting: fixed the analytic structure and the related accounts trees showing analytic accounts instead of analytic axes.
* Invoice: fixed a technical printing error shown instead of the missing printing settings message when ventilating or printing a ventilated invoice.
* Payment session: fixed an error when opening the payment sessions dashlet.
* Invoice term: fixed an error when changing the PFP validator of a term opened from a move line.
* Invoice: compute the invoice category for all invoice types, allow it to be filled from draft status, keep it when already filled and check it on server side at ventilation when printed.
* Account: fixed the VAT of works (704) and of commissions, rentals and staff provision (7082 to 7084) being due at invoicing instead of at payment in the French chart of accounts and demo data.
* Invoice: fixed VAT on payment counted twice when paying a customer invoice with a holdback.
* Doubtful customer batch: fixed every invoice after a failing one being reported in anomaly.

#### Bank Payment

* Bill of exchange: fixed the bank order of the customer invoice terms batch not settling the bills when its moves are generated.
* Payment mode: removed the 'International Direct Debit' bank order type from the selection as no process or file format is implemented for it.
* Bank order file format: added the pain.001.001.09.ict file format (national treasury transfer).
* Bank order file format: added the pain.001.001.03.sci.voi and pain.001.001.09.sci.voi file formats (SEPA instant credit transfer with verification of payee).
* Bank order file format: added the pain.001.001.02.sct.voi, pain.001.001.03.sct.voi and pain.001.001.09.sct.voi file formats (SEPA credit transfer with verification of payee).
* Bank order: added the support of BBAN and other bank details identifiers on the pain.001.001.09 credit transfer export.
* Bank order file format: added the pain.001.001.03.sci, pain.001.001.09.sci, pain.001.001.03.sct.int and pain.001.001.09.sct.int file formats (SEPA instant credit transfer).

#### Budget

* Budget: fixed partly invoiced orders no longer counted in the committed amount after a recompute.

#### Contract

* Contract: fixed the default payment mode on customer and supplier YEB contracts so that the generated credit notes can be validated.
* Contract: fixed a negative quantity on the invoice of a time-prorated contract when a contract line starts after the invoiced period; such a line is no longer invoiced for that period.
* Contract: fixed customer YEB/YER contracts being numbered with the supplier contract sequence.
* Contract: fixed grouped invoicing mixing the lines of the contracts on the invoice and separating the titles from their lines.
* Contract batch: fixed the invoicing batch invoicing archived contracts that are not shown in the concerned contracts.
* Contract: fixed the invoice line description showing "null" and a period ending before it starts when the contract line has no description or starts after the invoiced period.
* Contract: fixed the lines of several contracts being mixed and the pack totals being wrong on a grouped or merged invoice.

#### Human Resource

* Employee: fixed 'New employees' and 'Active employees' filters showing no employee.
* Expense: fixed the analytic distribution of kilometric lines staying at zero.

#### Production

* Sale order: fixed missing semi-finished sub lines and an incomplete personalized bill of materials when selecting a manufactured product, and prevented a product from having both a commercial BOM and a production bill of materials.
* Sale order line: included the subcontracting cost of outsourced operations in the cost price with the editable tree.
* Interco: fixed the quantity to produce on sale orders generated from an intercompany purchase order, so that 'Generate production order' now creates the manufacturing orders.

#### Project

* Project task: fixed sub-tasks created from the project task grid not taking the time unit of their parent task.

#### Purchase

* Purchase order: fixed the unit price incl. tax replaced by the catalog price on lines with frozen fields.
* Purchase order: fixed the fiscal position tax equivalence not applied to lines without product when the fiscal position changes.

#### Sale

* Sale order: the sub-lines are now archived with the version of the quotation and recovered with it, and the recovered lines are no longer archived.
* Sale order: fixed the fiscal position tax equivalence not applied to the tax of a line without product.

#### Stock

* Stock move: fixed tracking numbers staying reserved after merging planned stock moves.
* Incoterm: fixed the demo data codes translated in French, outdated names and the obsolete DAT rule replaced by DPU.
* Stock move: fixed the weight of grouped lines on the stock move printing.
* Stock move: fixed line sequences generated at 0 or repeated on generated stock moves.

#### Supplier Management

* Supplier request: fixed the purchase order total not updated after accepting a request from the menu, and the generated purchase orders not using the request's available quantity, estimated receipt date and the supplier's product name.
* Supplier consultation: fixed the purchase order generation that failed as soon as one line had no accepted supplier request, and that ordered the same lines again on each click.
* Purchase order: fixed duplication copying the supplier requests and the selected supplier of the order lines.

#### Supply Chain

* Sale order: fixed packaging estimation creating only half of the boxes when the product has a product packaging.
* Accounting cut-off: fixed receipts and deliveries invoiced after the closing date being missing or under-provisioned in the preview and the generated moves.
* Customer credit: fixed used credit counting twice the payments that already have an accounting entry when payment entries are not generated.
* Logistical form: fixed the quantity remaining to package of delivery lines after a change of real quantity or the removal of a packaging.
* Declaration of exchanges: fixed the CSV export that failed with a Hibernate error.

#### Talent

* Appraisal: fixed sending an appraisal without any warning when no email could be sent.

#### Intervention

* Intervention: fixed the survey not being generated when an intervention is planned from the mobile application.
* Intervention API: fixed the outdated version returned when adding or removing an equipment on an intervention with a generated survey.


### Developer

#### Base

- `TeamRepository` is now bound to the new `TeamBaseRepository` in axelor-base.
- `TeamProjectRepository` now extends `TeamBaseRepository` and is bound on `TeamBaseRepository`
  instead of `TeamRepository`.
- `MailFollowerRepository` is now bound to the new `MailFollowerBaseRepository` in axelor-base,
  which overrides `unfollow(MailFollower)`.

#### Account

Added `checkPrintingSettings(Invoice)` to `InvoicePrintService`.

---

- Removed `InvoiceCategoryServiceImpl#isInvoiceCategoryApplicable`.
- Removed the action `action-invoice-validate-check-invoice-category`, replaced by
  `InvoiceServiceImpl#checkInvoiceCategory` called in `ventilate`.

```sql
-- 1 = Draft: the invoice category will be computed at validation
UPDATE account_invoice SET invoice_category_select = NULL
WHERE status_select = 1 AND invoice_category_select IS NOT NULL;

DELETE FROM meta_action WHERE name = 'action-invoice-validate-check-invoice-category';
```

#### Bank Payment

Added `InvoiceTermService` as constructor parameter of `BankOrderValidationServiceImpl` and `BankOrderValidationServiceHRImpl`.

---

The 'International Direct Debit' value (4) of the `bankpayment.bank.order.type.select` selection is no longer offered in the
`orderTypeSelect` fields of the `bank-payment-payment-mode-form` view extension. Projects that implemented a process for this
bank order type must override these fields to add the value back to their `selection-in`.

---

New bank order file format pain.001.001.09.ict for the national treasury transfer (intra-group).
The file is the pain.001.001.09 credit transfer file, with the TREA category purpose and no
service level in the payment type information of the payment instruction. The file is sent
through EBICS with the code of the file format, which the bank must enable on the EBICS
contract. Customers using pain.xxx.cfonb160.ict must switch their payment modes to the new file
format.

The new BankOrderFile00100109ICTService generates this file; the files of the existing formats
are unchanged.

Existing installations must run the following migration script, which creates the file format
when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), '49', 'pain.001.001.09.ict',
       5, (SELECT id FROM base_currency WHERE code = 'EUR'),
       'pain.001.001.09.ict - Virement de trésorerie (intra groupe)',
       'Remise de virement de trésorerie (intra groupe) - Version 9',
       true, '1', false, 'structured'
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = 'pain.001.001.09.ict');
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for the new file format, otherwise the sending fails.

---

New bank order file formats for the SEPA instant credit transfer with verification of payee:
pain.001.001.03.sci.voi and pain.001.001.09.sci.voi (CFONB file format codes). They generate the
same file as the pain.001.001.03.sci and pain.001.001.09.sci file formats, with the INST local
instrument. The file is sent through EBICS with the code of the file format.

Existing installations must run the following migration script, which creates the two file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA instantané avec vérification du bénéficiaire',
       'Remise de virement SEPA instantané avec vérification du bénéficiaire - Version '
         || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('47', 'pain.001.001.03.sci.voi', '3', 'none'),
             ('48', 'pain.001.001.09.sci.voi', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

---

New bank order file formats pain.001.001.02.sct.voi, pain.001.001.03.sct.voi and
pain.001.001.09.sct.voi (SEPA credit transfer with verification of payee, CFONB VoP guide).
Each format generates the same file as the SEPA credit transfer format of the same version
(.sct), and is sent through EBICS with its code as file format.

Existing installations must run the following migration script, which creates the three file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA avec vérification du bénéficiaire',
       'Remise de virement SEPA avec vérification du bénéficiaire - Version ' || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('40', 'pain.001.001.02.sct.voi', '2', 'none'),
             ('41', 'pain.001.001.03.sct.voi', '3', 'none'),
             ('42', 'pain.001.001.09.sct.voi', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

---

The pain.001.001.09 export (SCT and XCT) now identifies the sender and receiver accounts according
to the identifier type of their bank: IBAN (unchanged), National with <Othr><Id/><SchmeNm><Cd>BBAN</Cd></SchmeNm></Othr>,
or Other with <Othr><Id/></Othr>. The pain.001.001.09.xct file format now accepts the IBAN,
National and Other identifiers in the init data.

Existing installations can run the following script to accept the BBAN and other identifiers on
the pain.001.001.09.xct file format:

```sql
UPDATE bankpayment_bank_order_file_format
    SET bank_details_type_select = '0,1,2'
    WHERE order_file_format_select = 'pain.001.001.09.xct' AND bank_details_type_select = '1';
```

---

New bank order file formats for the SEPA instant credit transfer: pain.001.001.03.sci and
pain.001.001.09.sci (CFONB file format codes), pain.001.001.03.sct.int and
pain.001.001.09.sct.int (codes used by some banks). Both codes of a version generate the same
file: the SEPA credit transfer file of that version, with the INST local instrument in the
payment type information of the payment instruction. In pain.001.001.09, the creditor agent is
omitted when the BIC of the receiver bank is unknown. The file is sent through EBICS with the
code of the file format.

The new BankOrderFile00100103SCIService and BankOrderFile00100109SCIService generate these
files. BankOrderFile00100103Service#createPaymentTypeInformation and
BankOrderFile00100109Service#createCreditorAgent were extracted to be overridden; the files of
the existing formats are unchanged.

Existing installations must run the following migration script, which creates the four file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA instantané',
       'Remise de virement SEPA instantané - Version ' || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('43', 'pain.001.001.03.sci', '3', 'none'),
             ('44', 'pain.001.001.03.sct.int', '3', 'none'),
             ('45', 'pain.001.001.09.sci', '9', 'structured'),
             ('46', 'pain.001.001.09.sct.int', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

#### Contract

Invoice lines generated from a contract no longer take the sequence of the contract line, they are numbered in generation order.
`InvoiceServiceImpl#getInvoiceLinesFromInvoiceList`, used by every invoice merge, now numbers the lines of all the merged invoices with a single counter, keeping the order of each invoice.

#### Human Resource

Added `ExpenseAnalyticService` as a constructor parameter of `KilometricExpenseServiceImpl`.

The kilometric fields of `expense-line-kilometric-grid` and `expense-line-kilometric-form` now call
`action-kilometric-allowance-group-compute` and `action-kilometric-allowance-group-compute-distance`.

#### Production

- Added `computeLineAndSubLinesFromProduct(SaleOrder, SaleOrderLine)` to `SaleOrderLineCommercialBomService`.
- Added `checkNoCommercialBom(Product)` and `checkCommercialAndDefaultBom(Product)` to `BillOfMaterialCheckService`.
- Added `BillOfMaterialCheckService` as a constructor parameter of `SaleOrderLineProductProductionServiceImpl`.
- The `onSave` of `product-form` is now `action-product-group-production-onsave` (production), which calls
  `action-product-method-check-commercial-and-default-bom` and then `action-group-product-onsave`.
- The `onChange` of `productCompanyListPanel` in `product-form` is now
  `action-product-group-production-product-company-list-onchange` (production), which calls
  `action-product-method-check-commercial-and-default-bom` and then `save`.

---

- Added `OperationOrderOutsourceCostService` with `getProductUnit(Product)`, `computeQty(Long, Unit)` and `computeSubcontractingCost(Set<Product>, long, Company)`.
- Added `computeSubTotalCostPrice(SaleOrderLineDetails, SaleOrder, SaleOrderLine)` to `SaleOrderLineDetailsPriceService`.
- Added `OperationOrderOutsourceCostService` as a constructor parameter of `OperationOrderOutsourceServiceImpl`.
- Added `ProdProcessLineComputationService` and `OperationOrderOutsourceCostService` as constructor parameters of `SaleOrderLineDetailsPriceServiceImpl` and `SaleOrderLineCostPriceComputeProductionServiceImpl`.

#### Sale

- `SaleOrderLineTaxService.setTaxEquiv(SaleOrder, SaleOrderLine)` now throws `AxelorException`.
- Added `TaxService` as a constructor parameter of `SaleOrderLineTaxServiceImpl`.

#### Stock

`StockMoveService.setMergedStatus(StockMove)` now throws `AxelorException`.

#### Supply Chain

- Added `getQtyInvoicedAtDate(StockMoveLine, LocalDate)` to `StockMoveLineServiceSupplychain`.
- `StockMoveLineServiceSupplychain.getAmountNotInvoiced(StockMoveLine, boolean, boolean, boolean)` and
  `getAmountNotInvoiced(StockMoveLine, PurchaseOrderLine, SaleOrderLine, boolean, boolean, boolean)` now take a
  `LocalDate` move date as second parameter.
- Added `getStockMoveLineIdsToPreview(AccountingBatch)` to `AccountingCutOffSupplyChainService`.
- `AccountingCutOffSupplyChainService.getStockMoveLines(Batch)` now throws `AxelorException`.
- `AccountingCutOffSupplyChainServiceImpl.checkStockMoveLine` now takes a `LocalDate` move date as last parameter
  and throws `AxelorException`.
- The domain of the action `action-supplychain-batch-view-preview-stock-move-lines-to-process` is now
  `self.id IN :_stockMoveLineIdList`, computed by `getStockMoveLineIdsToPreview(AccountingBatch)`.

---

Added `computeQtyRemainingToPackage(Long, BigDecimal)` to `PackagingStockMoveLineService`.

Packagings removed with the delete icon of a logistical form were only detached from it and stayed
in the database with their sub-packagings and lines, still counted as packaged on their delivery
lines. The following script deletes the top-level packagings without logistical form or sale order
whose deliveries are all on a logistical form, with their sub-packagings and lines, and recomputes
the quantity remaining to package of the delivery lines concerned. Please check data before
applying.

```sql
WITH RECURSIVE orphan_packaging AS (
  SELECT p.id
  FROM supplychain_packaging p
  WHERE p.parent_packaging IS NULL
    AND p.logistical_form IS NULL
    AND p.sale_order IS NULL
    AND NOT EXISTS (
      SELECT 1
      FROM supplychain_packaging_stock_move_set s
      JOIN stock_stock_move sm ON sm.id = s.stock_move_set
      WHERE s.supplychain_packaging = p.id
        AND sm.logistical_form IS NULL)
  UNION ALL
  SELECT child.id
  FROM supplychain_packaging child
  JOIN orphan_packaging parent ON child.parent_packaging = parent.id
),
updated_stock_move_line AS (
  UPDATE stock_stock_move_line sml
  SET qty_remaining_to_package = sml.real_qty - COALESCE(
        (SELECT SUM(pl.qty)
         FROM supplychain_packaging_line pl
         WHERE pl.stock_move_line = sml.id
           AND NOT EXISTS (SELECT 1 FROM orphan_packaging o WHERE o.id = pl.packaging)), 0),
      version = sml.version + 1
  WHERE sml.id IN (
    SELECT pl.stock_move_line
    FROM supplychain_packaging_line pl
    JOIN orphan_packaging o ON o.id = pl.packaging)
),
deleted_packaging_line AS (
  DELETE FROM supplychain_packaging_line
  WHERE packaging IN (SELECT id FROM orphan_packaging)
),
deleted_stock_move_link AS (
  DELETE FROM supplychain_packaging_stock_move_set
  WHERE supplychain_packaging IN (SELECT id FROM orphan_packaging)
)
DELETE FROM supplychain_packaging
WHERE id IN (SELECT id FROM orphan_packaging);
```

## [9.2.4] (2026-12-10)

### Fixes
#### Base

* Company: fixed bank details with an invalid IBAN being saved from the company form.
* Partner: fixed the error when saving a company after creating a contact from its contact list.
* Partner: when partners are merged, the customer, supplier, carrier, subcontractor and third-party payer properties of all merged partners are now kept.
* Product: fixed company-specific values (average price, last purchase price, ...) not being kept up to date while product companies are not shown.
* Security: upgraded Apache Tika to fix the XXE vulnerability CVE-2025-66516.
* Bank details: fixed the IBAN field being editable when no bank is selected.
* Data backup: fixed translations of translatable fields not being saved in the backup and restored.
* Period: fixed the adjustment history end date left empty when an adjusted period was permanently closed or closed with its fiscal year.
* Sale order: fixed addresses created from the delivery or invoicing address field not being typed as delivery or invoicing address of the customer.
* Partner: fixed the merge of two partners failing when they share a contact.

#### Account

* Move: fixed the empty PFP validator and missing PFP buttons on manual purchase moves when PFP on supplier refunds is disabled.
* Debt recovery: fixed debts coming from a move without invoice that never went past the first reminder level.
* Payment session: improved the performance of cancelling a session and searching due terms.
* Fixed asset: fixed the fiscal and IFRS first depreciation dates that could be saved before the acquisition date, which then blocked any later save.
* Move: fixed the 'Generate counterpart' button hidden on treasury journals with the payment functional origin, and the counterpart using the bank account of another company bank details in multi-bank.
* Payment voucher: fixed the confirmed customer and supplier payment filters showing canceled payments instead of confirmed ones, and removed the redundant 'Customer payments waiting for deposit slip' filter.
* Fixed asset: fixed the disposal dated the first service date failing because of a zero-amount depreciation entry.
* Partner: fixed the partner reference and name kept on move lines after merging duplicated partners.
* Invoice: fixed the bank details modified on the invoice not being applied to the invoice terms that are in a payment session but not selected in it.
* Invoice: fixed the company bank details selection that only offered the factors' bank accounts on supplier invoices and credit notes of a factorized customer.
* Move: fixed simulated moves generated by the closure/opening batch that were reconciled together and could no longer be deleted.
* Partner: fixed the balance and used credit of the kept partner not being updated after merging duplicate partners.
* Cheque rejection: fixed the payment voucher list that never showed any voucher.
* Partner general ledger: fixed the running balance that was not reset for each partner or account.
* Loans: fixed the interest added to the remaining debt by a deferral being lost when the installments are not recomputed: the following installments now start from the increased remaining debt and the last installment repays it.
* Invoice payment: fixed an error written in the server logs when registering a payment from an invoice.
* Accounting batch: fixed the close/open annual accounts batch failing without end date when the result is zero.
* Journal: fixed the name and code still being editable on an active journal without moves.
* Invoice: fixed the deletion of an unmodified invoice term on a ventilated invoice, which was saved without error and left part of the total without any term.
* Invoice: fixed an unclear error message when invoicing an order line whose tax comes from the product accounting configuration, and added a warning on sale order and invoice lines when the tax is not allowed on the accounting account.
* Reimbursement: fixed the CFONB export failing with a technical error instead of asking to configure the bank address when the beneficiary's bank details have no domiciliation.

#### Bank Payment

* Bank reconciliation: fixed the move lines to reconcile list not refreshed after selecting or unselecting a bank reconciliation line.
* Payment voucher: fixed the duplicated payment keeping the bank order of the original, so its confirmation created no bank order and generated the accounting move at once.
* Bank order: fixed the cancellation of a payment session bank order that sometimes restored the offset credit note amount twice on the invoice term.
* Direct debit: fixed instalments of a payment schedule that pay off their invoice not being added to the bank order generated by the batch.

#### Contract

* Contract: fixed supplier contract lines proposing the sale price and sales unit of the product instead of the purchase price (or supplier catalog price) and purchase unit.

#### Sale

* Sale order: fixed an error when generating the order from a quotation containing a stock-managed product while quotations and orders are split.
* Sale order: fixed the currently ordered amount of the order confirmation pop-up ignoring line discounts and differing from the generated order.
* Configurator creator: fixed the export failing when an attribute targets a custom model.
* Sale order: fixed new quotations saved without status or number when the company has an incomplete stock or sales configuration.

#### Stock

* Stock move, purchase request, timesheet: fixed the status that could still be changed through the generic REST API by saving a linked record or with a mass update.

#### Supplier Management

* Purchase order line: fixed the concurrent modification error when saving the order after accepting a supplier request from the line.

#### Supply Chain

* Sale order: fixed purchase order generation taking non-purchasable products and lines not supplied by purchase.
* Stock rules batch: fixed a stock rule in error preventing the purchase orders of the following stock rules from being generated.


### Developer

#### Base

- Added `getInvalidIbanList(List<BankDetails>)` to `BankDetailsService`.
- Added `action-company-iban-check-on-save` at the start of the `onSave` of `company-form`.

---

- The button `Convert into an individual partner` of `partner-contact-form` is hidden while the contact is
  opened from the contact list of a company, as the contact is not linked to it until the company is saved.
- Removed `PartnerController.prefillMainPartnerFromParent`.
- Removed the action `action-partner-method-prefill-main-partner-from-parent` from the `onNew` of
  `partner-contact-form` and from the action group `action-group-partner-contact-onNew`.

```sql
DELETE FROM meta_action WHERE name = 'action-partner-method-prefill-main-partner-from-parent';
```

---

`libs.tika` (`org.apache.tika:tika-core`) is upgraded from 2.6.0 to 3.3.2 in `libs.gradle`
to fix CVE-2025-66516 (XXE). Custom modules relying on `libs.tika` or on Tika 2.x APIs
must be checked for compatibility with Tika 3.x.

#### Account

`DebtRecoveryService.isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>)` now also takes the invoice term
set of the previous run: `isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>, Set<InvoiceTerm>)`.

---

- Added `action-fixed-asset-validate-check-fiscal-first-depreciation-date` and
  `action-fixed-asset-validate-check-ifrs-first-depreciation-date` to the action group
  `action-group-fixed-asset-onsave`: the fiscal one after `action-fixed-asset-category-record-compute-duration`,
  only if `depreciationPlanSelect` contains "1", "3" or "4"; the IFRS one after
  `action-fixed-asset-validate-check-first-depreciation-date`, only if `depreciationPlanSelect` contains "4".
  Both come before `action-group-account-fixed-asset-failover-control`.

---

Added `AppAccountService` as a constructor parameter of `MoveCounterPartServiceImpl`.

---

- Removed the filter `payment-voucher-filters-customer-payments-waiting-for-deposit-slip` from the search filters
  `payment-voucher-filters`.
- The filters `payment-voucher-filters-confirmed-customer-payments` and `payment-voucher-filters-confirmed-supplier-payments`
  now target the confirmed status (`statusSelect = 2`) instead of the canceled one (`statusSelect = 3`).

---

- Added `manageMoveLinePartnerFields(List<Object>, Object)` to `DuplicateObjectsAccountObserver`, called from
  `onDuplicateObjectsBeforeRemove`: when partners are merged, it updates the `partnerId`, `partnerFullName` and,
  if the original partner has a reference, the `partnerSeq` of the move lines of the duplicated partners that
  have a partner reference or full name, from the original partner.

---

- Added `removeSimulatedMoveReconciles(Move)` to `MoveRemoveService`: it unreconciles and deletes the
  reconciles of a simulated move, and is now called by `MoveManagementRepository#remove` for any move that is not
  new (it does nothing unless the move is simulated).

---

- Added the protected method `rebaseKeepingInstallmentTotals(Loan, List<LoanLine>, BigDecimal, BigDecimal)` to
  `LoanAdjustmentServiceImpl`, called when the interest is capitalized by a deferral without recomputing the installments.

---

- Removed the action `action-attrs-account-journal-readonly-if-account-in-move-line`, and its calls from
  `action-journal-group-on-load-actions` and `action-journal-group-on-new-actions`.
- Removed the `$isReadOnly` field and the `readonlyIf` conditions of the `name`, `code` and `company`
  fields from `journal-form`. Customizations referencing `$isReadOnly` must be adapted.

```sql
DELETE FROM meta_action WHERE name = 'action-attrs-account-journal-readonly-if-account-in-move-line';
```

---

- Added `getTaxNotAuthorizedOnAccountMessage(Set<TaxLine>, Product, Account, boolean)` to `InvoiceLineCheckService`.
- Added `getTaxNotAuthorizedOnAccountMessage(SaleOrderLine, SaleOrder)` to `SaleOrderLineCheckSupplychainService`.
- Added `AccountManagementAccountService` and `InvoiceLineCheckService` as constructor parameters of
  `SaleOrderLineCheckSupplychainServiceImpl`.
- Added the protected method `checkProductTaxLineSetAuthorizedOnAccount(InvoiceLine)` to `InvoiceLineGenerator`,
  called by `createInvoiceLine` when the taxes are taken from the product accounting configuration
  (`determineTaxLine()`).

#### Bank Payment

- Added `getRequestMoveLinesForSelectedLinesBalance()` to `BankReconciliationQueryService`.
- Added `action-bank-reconciliation-attrs-refresh-unreconciled-move-lines` at the end of the action group
  `action-bank-reconciliation-onload-group`.

---

- Added `InvoicePaymentRepository` and `InvoiceTermPaymentRepository` as constructor parameters of
  `MoveCancelBankPaymentServiceImpl`.

#### Contract

- Added `SupplierCatalogService` as a constructor parameter of `ContractLineServiceImpl`.

#### Sale

- `SaleOrderConfirmController.computeCurrentlyTotalOrdered(SaleOrder, List<Map<String, Object>>)` now
  throws `AxelorException`.
- Added the `SaleOrderSplitComputeService` service and its `SaleOrderSplitComputeServiceImpl`
  implementation (`computeAmountToOrder(SaleOrder, Map<Long, BigDecimal>)`), bound in `SaleModule`. The
  implementation constructor takes `SaleOrderRepository`, `SaleOrderLineRepository`,
  `SaleOrderLineOnChangeService` and `SaleOrderComputeService`.

---

Added `setDraftStatus(SaleOrder)` to `SaleOrderInitValueService`.

#### Stock

- Added `checkNestedStatusUnchanged(Class, Map, Class)` to `WorkflowStatusGuardService`.
- Added `checkMassUpdateStatusUnchanged(Map)` to `WorkflowStatusGuardService`.
- Added the abstract `WorkflowStatusGuardObserver` (axelor-base), extended by
  `StockMoveStatusGuardObserver`, `PurchaseRequestStatusGuardObserver` and
  `TimesheetStatusGuardObserver`.
- A generic save (`/ws/rest`) that carries a stock move, purchase request or timesheet with its
  version and a new `statusSelect` inside another record, and `updateMass` with `statusSelect` on
  these models, are now refused.

#### Supplier Management

A supplier request accepted from the purchase order line popup is no longer saved right away: it is applied on screen and saved with the purchase order.
The `Accept` button of `purchase-order-supplier-line-form` now calls `action-purchase-order-supplier-line-group-accept` instead of
`save,action-purchase-order-supplier-line-method-accept,save`.

#### Supply Chain

- Added `checkPurchasableSaleSupply(Product)` to `ProductService`.
- Added `CompanyRepository` as a constructor parameter of `ProductServiceImpl`,
  `ProductServicePurchaseImpl` and `ProductSupplychainServiceImpl`.
- Added `checkPurchasable(SaleOrderLine, Company)` to `SaleOrderPurchaseService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderPurchaseServiceImpl`.
- Added `checkPurchasableSaleSupply(SaleOrder)` to `SaleOrderLineCheckSupplychainService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderLineCheckSupplychainServiceImpl`.
- Added the action `action-product-method-check-purchasable-sale-supply` to the action group
  `action-group-product-onsave`.

## [9.2.3] (2026-12-04)

### Fixes
#### Base

* Unit conversion: fixed conversions failing, and stock quantities staying empty on products, when the application cache uses Redisson.
* User preferences: fixed the trading name list showing the trading names of other companies and the trading name not being emptied when the active company changes.
* Tax line: fixed the name and full name of a tax line without a value, and they no longer load the base app configuration.

#### Account

* Trading name: fixed the analytic distribution template panel being hidden when the company's analytic distribution type is 'Per trading name'.
* Move: fixed the reversal of a move with non-deductible VAT that failed on the tax amount check.
* Fixed asset: fixed untranslated field labels in the disposal wizard.
* Move template: fixed move generation blocked when the partner to debit and the partner to credit are different.
* Accounting: fixed the validation of a reconcile group proposal keeping an orphan reconcile, without any message, when the payment difference move could not be generated.
* Debt recovery: fixed terms of invoices blocked for debt recovery still listed in the invoice terms concerned by the debt recovery.
* Move line: reconciling a line blocked by a pending payment now shows the message naming that line instead of the generic debit and credit message, and no reconciliation is done.
* Invoice: fixed the invoice terms keeping the old bank details when the bank details, the partner or the payment mode of the invoice changed.
* Move line: the shift into irrecoverable from a move line is now refused when the move is not generated from an invoice, when the account is not a customer account or when the line is already settled.
* Move: fixed the payment difference move description not filled with the journal label.
* Invoice printing: fixed the linked advance payments amount and the total to pay on balance invoices with several advance payment imputations.

#### Bank Payment

* Bank reconciliation: fixed the automatic accounting generating moves for only part of the bank statement lines when the reconciliation has more than 10 lines.
* Bank order: fixed the payment voucher staying confirmed after its bank order was cancelled.

#### Contract

* Contract: fixed the duplication of an active contract, the copy is now in draft without start date and the original contract is no longer modified.

#### CRM

* Partner: fixed the access error and incomplete form when a user with read-only rights on partners opens a customer, supplier or prospect.
* Opportunity dashboards: fixed won opportunities charts by salesperson and by lead source counting opportunities of every status.
* Partner: fixed the size filled from the Sirene API, which did not match the employee range returned by the API.

#### Production

* Manufacturing order: fixed the error displayed instead of the start message when starting the order or one of its operations writes many records.
* Sale configurator: fixed an error when regenerating a quotation line from a configurator that does not generate a product.
* Manufacturing order: fixed the error 'Format specifier' displayed instead of the message when planning a manufacturing order before today's date.

#### Quality

* Quality alert: fixed the Reference column displayed twice in the grid view.

#### Stock

* Stock move line: the partner of the stock move now opens its form in the pop-up from the stock move line form.
* Stock move: fixed 'Ship/Receive all products' and 'Fill real quantities' shown on realized, merged and canceled stock moves.
* Stock location: fixed the 'Include out of stock products' setting ignored by the financial data printing when Business Project is installed.


### Developer

#### Base

`AppBaseServiceImpl#getNbDecimalDigitForTaxRate()` no longer calls `getAppBase()`: it reads only the
`nbDecimalDigitForTaxRate` value, without triggering a flush, and returns `DEFAULT_NB_DECIMAL_DIGITS`
when there is no base app configuration or no value. Overrides must keep this behaviour, as the
method is called from the computed name and full name of `TaxLine`.

#### Account

- Added `letterOrThrow(ReconcileGroup)` to `ReconcileGroupLetterService`.
- Added `PaymentService` as a constructor parameter of `ReconcileGroupLetterServiceImpl`.

---

- Added `updateInvoiceTermsBankDetails(Invoice)` to `InvoiceTermService`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-group-account-invoice-partner-onchange-client`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-invoice-group-payment-mode-onchange`.

---

Added `IrrecoverableService#checkMoveLineCanPassInIrrecoverable`, called by `MoveLineController#passInIrrecoverable`
before shifting the move line into irrecoverable. The invoice and payment schedule paths are unchanged.

#### Bank Payment

`BankReconciliationMoveGenerationServiceImpl#generateMovesAutoAccounting` now reads the bank reconciliation lines
ordered by id, 10 at a time, resuming after the last line read (`self.id > :lastId`) instead of using an offset
without sort order. Overrides must keep a stable reading order, as the lines are modified while they are read.

#### CRM

Removed the `partnerStatus` field from the `action-partner-record-set-from-crm` action.

---

`CrmPartnerGenerateServiceImpl#getEmployeeCountCode(int)` is deprecated and no longer used: the Sirene
API returns an INSEE employee range code, not an employee count. The new method
`getSizeSelect(String)` converts this code into the value of the selection `crm.lead.size.select`.
It returns 0, the empty value of the field, for the code "00" (no employee): the size of the partner
is then emptied and the range of the legal unit is no longer used. It returns null for the code "NN"
(non-employer unit), and the range of the legal unit is used instead.

#### Stock

The `IncludeOutOfStock` parameter of the `StockLocation XLSX` BIRT template now has the import id
`745` instead of `741`. On a database that already ran the 9.2.1 script, run:

```sql
UPDATE base_birt_template_parameter p SET import_id = '745'
FROM base_birt_template t
WHERE t.id = p.birt_template AND t.import_id = '123' AND p.name = 'IncludeOutOfStock';

INSERT INTO base_birt_template_parameter (id, version, name, type, value, birt_template, import_id)
SELECT nextval('base_birt_template_parameter_seq'), 0, 'IncludeOutOfStock', 'boolean',
       '${hasVariable(''IncludeOutOfStock'')?IncludeOutOfStock:stockLocation?.includeOutOfStock}',
       t.id, CASE t.import_id WHEN '27' THEN '740' ELSE '745' END
FROM base_birt_template t
WHERE t.import_id IN ('27', '123')
  AND NOT EXISTS (SELECT 1 FROM base_birt_template_parameter p
                  WHERE p.birt_template = t.id AND p.name = 'IncludeOutOfStock');
```

## [9.2.2] (2026-11-27)

### Fixes
#### Base

* Upgrade to AOP 8.2.7
* PDF signature: fixed a memory leak after a hot redeployment of the application when PDF files were digitally signed.
* Sale order/Purchase order: fixed the server error when selecting the tax number, and similar errors on project, product, invoice and other forms.
* Product: fixed economic manufacturing order quantity shown for bought semi-finished products and hidden for produced ones.

#### Account

* Accounting batch: fixed the reimbursement export always reporting an anomaly and not generating the CFONB transfer file.
* Loans: fixed 'Cancel deferral' not restoring the original schedule after a deferral with interest added to the remaining debt and recomputed installments.
* Move: fixed generated tax lines ignoring the VAT system selected on the original line.
* Payment schedule: fixed direct debit of the next schedule lines failing once one of the schedule invoices is fully paid.
* Invoice: fixed the ventilation error message showing the first ventilated invoice date after the invoice date instead of the last one.
* DAS2: fixed payments reconciled after their payment date being declared in the year of the reconciliation.
* Reimbursement: an inactive default bank account is no longer used, the reimbursement is created with the 'To validate' status and without bank account.
* Invoice term: fixed substitute PFP validators not being able to validate or refuse the invoice terms of the validator they replace, and not seeing them in 'My awaiting PFP'.
* Accounting cut-off: fixed the origin of generated moves, which used the provisional number of the original move instead of its origin.
* Move: fixed the cut off wizard dates remaining editable once the cut off move has been generated.
* Payment session: fixed no term being retrieved when the recipient type is Employee.
* Loan: an installment with a negative amount or a capital above the remaining debt can no longer be saved.

#### Bank Payment

* Bank reconciliation: fixed automatic reconciliation saving a match that exceeds the move line amount and blocking the validation.
* Payment session: fixed payment moves not generated at bank order realization when the bank order is confirmed automatically.
* Bank reconciliation: fixed the reconciled amount counted twice on the cash move line of the move generated when validating a bank reconciliation.
* Accounting batch: fixed the direct debit of payment schedules posting a second payment move for the same instalment when the accounting trigger of the payment mode is Immediate.
* Bank details: fixed the camt.053 bank statement lines missing from the bank details tree and the bank details balance button.
* Bank reconciliation: fixed 'Multiple reconciles' giving no confidence index colour, splitting an already split line on the full statement amount, and showing the statement remaining amount on every line instead of the line's own remaining amount.
* Bank reconciliation: fixed the analytic distribution template of the bank reconciliation line being ignored when validating the reconciliation.
* Bank reconciliation: fixed the date of the unreconciled move lines in the printing.

#### Budget

* Budget: fixed the budget checks not being run when ventilating an invoice if another module overrides the ventilate buttons.
* Budget: fixed the simulated amount of the budget and of the global budget staying at 0 when an account move with a budget imputation is simulated.
* Invoice: hide the budget distribution table in mono budget
* Global budget: fixed the amount of each line replaced by the expected amount when updating the dates, and recomputed the expected amount after the periods are regenerated.

#### CRM

* Opportunity: fixed events being duplicated when duplicating an opportunity.
* Event: the 'Create event' action from the Tools menu now keeps the opportunity of the source event.

#### Fleet

* Vehicle: fixed the empty name of vehicles created by import or through the API.
* Fleet : fixed inconsistent demo data (vehicle acquisition dates, contracts linked to a vehicle with costs, employee drivers, fuel logs in the past).

#### Helpdesk

* Ticket: the status API used by the mobile application no longer starts, stops or cancels a timer when 'Manage Timer' is disabled.
* Helpdesk: the help of the SLA option no longer mentions alerts that do not exist, and the French labels of the SLA policy form ('Apply on', 'Reach stage') and of the 'SLA completed' indicator have been corrected.
* Ticket: fixed the start date not being saved when starting a ticket, and the end date not being set when closing a ticket from the screen or the mobile app.
* Helpdesk: fixed the 'Current tickets' menu listing resolved and closed tickets, the 'Resolved' bars of the ticket charts ignoring closed tickets, the SLA charts computing their percentages on all the tickets of the database instead of those of the SLA and staying empty for an SLA without team, and the 'User' field of the SLA charts per user proposing no user.
* Ticket: fixed the SLA policy selection: the minimum priority now includes higher priorities, the stage to reach is required and the most specific policy is applied.
* Helpdesk: fixed email fetching failing on emails that are not replies to an email sent from the application.

#### Human Resource

* Project: fixed the help of the option that excludes a project from the timesheet editor, which described the opposite behaviour.

#### Maintenance

* Maintenance order: fixed maintenance order hours being added to the machine operating duration.
* Equipment maintenance: fixed the cycle-based maintenance period being editable although the preventive maintenance batch does not use it.
* Preventive maintenance: the next maintenance date and the operating hours reference of the equipment are now updated when the request is completed, not when the batch creates it.

#### Purchase

* Purchase order line: fixed the A.T.I. unit price doubled when a non-deductible tax is set with the VAT, also on the generated invoices, receptions and invoice lines.

#### Stock

* Stock move, purchase request, timesheet: the status can no longer be changed through the generic REST API, only through the record actions. A realized stock move can no longer be realized a second time.
* Stock location: fixed the empty total sale value in the location financial data printing.
* Freight carrier mode: the French label is now 'Prestation de transport' instead of 'Mode de transporteur'.
* Stock move: the API internal move creation now checks the read access on the stock locations and the write access on the created move before realizing it, and fills the trading name from the source stock location.

#### Supplier Management

* Supplier request: fixed the unit price of supplier offers being rounded to 2 decimals instead of using the number of decimal digits configured for unit prices, and the accepted offer price not being used on the generated supplier purchase orders.

#### Supply Chain

* Purchase order: cancelling a purchase order is now blocked, without cancelling any receipt, when one of its receipts cannot be cancelled.
* Sale order: fixed the invoiced amount counting the pack total when the end of pack line shows the total.
* Accounting cut-off: fixed the empty not invoiced amount and the missing cut-off entry for deliveries and receipts without order.
* Mass customer stock move invoicing: fixed the deliveries offered when the validation step for invoicing is enabled.
* Invoicing: fixed sale orders invoiced twice from the order and from its deliveries, and receipts invoiced again after a refund.


### Developer

#### Bank Payment

`BankReconciliationValidateService` no longer sets `bankReconciledAmount` on the cash move line
when it generates the move of a bank reconciliation line: `BankReconciliationLineService.updateBankReconciledAmounts`,
which is cumulative, adds it once.

Moves generated before this fix keep a reconciled amount equal to twice their amount. To repair them,
run this query on the database (it only touches move lines whose reconciled amount is exactly
twice the amount of the posted bank reconciliation lines pointing to them):

```
UPDATE account_move_line ml
SET bank_reconciled_amount = brl.total
FROM (
  SELECT move_line, SUM(debit + credit) AS total
  FROM bankpayment_bank_reconciliation_line
  WHERE move_line IS NOT NULL AND is_posted = TRUE
  GROUP BY move_line
) brl
WHERE ml.id = brl.move_line
  AND ml.bank_reconciled_amount = 2 * brl.total;
```

---

- `action-bank-details-view-show-bank-statement-lines` and
  `action-bank-details-view-show-bank-statement-lines-final-balance` now open
  `BankStatementLine` with the new grid `bank-statement-line-bank-details-grid` and the form
  `bank-statement-line-form` instead of `bank-statement-line-afb-120-grid` and
  `bank-statement-line-afb-120-form`.
- The search filters `bank-statement-line-afb-120-filters` now target `BankStatementLine`.

---

Added `MoveLineComputeAnalyticService` and `AnalyticLineService` as constructor parameters of
`BankReconciliationValidateService`.

#### Budget

```sql
DELETE FROM meta_action WHERE name IN ('action-budget-invoice-group-ventilate-button', 'action-budget-invoice-group-validate-and-ventilate-button');
```

---

`BudgetToolsServiceImpl#computeBudgetAmountMap` (used by `BudgetComputeServiceImpl#computeBudgetFieldsWithLines`
on every budget save, and by the budget form) now keeps the current `simulatedAmount` of the budget instead of
resetting it to zero, and computes `availableAmountWithSimulated` from it. The simulated amount is not derived from the
budget lines, it is set by `BudgetService#computeTotalSimulatedAmount` from the simulated moves.

Existing databases: the simulated amount of a budget that currently has simulated moves is corrected the next time one of
its moves is simulated, accounted in daybook or deleted. No migration script is provided.

#### Helpdesk

The constructor of `TicketUpdateRestServiceImpl` has a new injected parameter: `AppHelpdeskService`.

Implementations extending this class must accept and forward the new constructor parameter.

---

The action groups `action-ticket-group-on-start` and `action-ticket-group-on-close` have been changed and now call
the new action groups `action-ticket-group-fill-start-date` and `action-ticket-group-fill-end-date`.
Modules overriding `action-ticket-group-on-start` or `action-ticket-group-on-close` must apply this change too.

`TicketUpdateRestServiceImpl` has a new protected method `fillEndDate(Ticket, LocalDateTime)`, used by
`handleStop` and `handleClose`.

---

Added getResolvedAndClosedStatusIds() to TicketStatusService. Custom classes implementing this
interface without extending TicketStatusServiceImpl must implement it.

The action helpdesk.ticket.current of the 'Current tickets' menu is now an action-method calling
TicketController.showCurrentTickets(), which excludes the resolved and closed statuses of the
helpdesk configuration. The SQL datasets of the ticket and SLA charts of the helpdesk dashboards
and the domain of the user search field of the SLA charts per user have changed. Views overriding
them by name in custom modules keep their previous behaviour. The SLA charts per team now count
all the tickets of the selected SLA and no longer filter on the active team of the assignee.

---

TicketServiceImpl.computeSLA: an SLA policy now matches a ticket when its minimum priority is
empty or lower than or equal to the priority of the ticket (it was compared by equality). Among the
matching policies whose stage to reach is not reached yet, the applied one is the most specific: a
policy with a team before a policy for any team, then a policy with a ticket type before a policy
for any type, then the highest minimum priority (empty counts as the lowest), then the closest
stage to reach, then the smallest id. New protected methods getMatchingSlaList(Ticket),
getSlaTeam(Ticket) and getSlaComparator().

The stage to reach is now required in the SLA policy form (sla-form); the domain is unchanged. SLA
policies without a stage to reach have not been applied since 8.0.0 and are still not applied: fill
their stage to reach to apply them. To list them:

```sql
SELECT id, name FROM helpdesk_sla WHERE reach_stage_ticket_status IS NULL;
```

The SLA policy and the deadline of the existing tickets are recomputed at their next save only.

#### Purchase

- Added `TaxRateService` as a constructor parameter of `ProductPriceServiceImpl`.
- Changed the `TaxService` constructor parameter of `PurchaseOrderStockServiceImpl` to `TaxAccountService`.
- Changed the `TaxService` constructor parameter of `InvoiceLineOrderServiceImpl` to `TaxAccountService`.

#### Stock

The new `WorkflowStatusGuardService.checkStatusUnchanged(repository, json)` (axelor-base) refuses a
generic save (`/ws/rest`, web client) that changes the `statusSelect` of an existing record sent
with its current version. It is called from the `validate()` method of
`StockMoveManagementRepository`, `PurchaseRequestManagementRepository` and `TimesheetHRRepository`:
overrides of `validate()` in subclasses must call `super.validate(json, context)`. Record creation,
records nested in the save of another record and mass updates are not checked.

Custom code or integrations that changed `statusSelect` of stock moves, purchase requests or
timesheets through `/ws/rest` must use the record actions or the dedicated `/ws/aos` API instead.

---

`StockMoveService.createStockMoveMobility(StockLocation, StockLocation, Company, List)` no longer realizes
the stock move: it returns the planned move. The realization is done by
`StockMoveRestController.createInternalStockMove` after checking the write access on the created move.

Implementations calling this method and expecting a realized move must call
`StockMoveService.realize(StockMove)` themselves.

#### Supplier Management

-- Script
ALTER TABLE suppliermanagement_purchase_order_supplier_line ALTER COLUMN price TYPE numeric(20,10);

#### Supply Chain

Added `AppSupplychainService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.

---

- Added `checkInvoiceLineQuantities(Invoice)` to `SaleOrderInvoiceService`.
- Added `updateSaleOrderStockMoveInvoicing(SaleOrder)` to `StockMoveInvoiceService`.
- Added `computeCumulativeQty(SaleOrderLine)` to `SaleOrderLineSublineService`.
- Added `UnitConversionService`, `InvoiceLineRepository` and `SaleOrderLineSublineService` as constructor
  parameters of `SaleOrderInvoiceServiceImpl`, `SaleOrderInvoiceContractServiceImpl` and
  `SaleOrderBudgetServiceImpl`.
- Added `SaleOrderLineSublineService` as a constructor parameter of `StockMoveInvoiceServiceImpl` and
  `StockMoveInvoiceBudgetServiceImpl`.
- Added `SaleOrderInvoiceService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.
- Removed `allocateInvoiceLines` and `allocateUnlinkedInvoiceLines` from `StockMoveInvoiceServiceImpl`.
- Removed the action `action-app-supplychain-validate-invoice-generation`.

```sql
DELETE FROM meta_action WHERE name = 'action-app-supplychain-validate-invoice-generation';
```

## [9.2.1] (2026-11-13)

### Fixes
#### Base

* Upgrade to AOP 8.2.6
* User: fixed the save failing on a raw SQL error when the email of the partner is already used by another user.
* App check: axelor-sale, axelor-crm, axelor-account, axelor-stock and axelor-talent no longer change the behaviour of the modules they extend when their app is not installed.
* Email: fixed the `extend target not found` error on `$statusSelectTag` when loading the email form, by removing the status tag extension that duplicated the one of the message module.
* Partner: fixed the error displayed when opening the indicators from a customer form.
* Duplicate objects: other modules can now add their own processing when merging duplicate records.
* Product : moved 'Characteristics' to panel quality.
* Added a build check making sure a module does not alter the behaviour of the modules it extends when its own app is not installed.
* Demo data: added the Services product family to the advance payment invoice product so that advance payment invoices can be generated.
* App check: the app checks guarding the service overrides no longer query the database on each call.
* Update axelor-utils to 4.0.3.
* ABC analysis: fixed cumulated percentages not reaching exactly 100 % on the last line, which could leave the last product without a class.
* Product: the shipping costs product checkbox is now available on service products, a shipping costs product created from the sales configuration is a sellable service by default, and shipping cost lines are no longer included in deliveries and receptions whatever the product type.
* Partner: fixed the duplicate registration number check skipped when editing a partner and missing numbers written with dots, slashes or dashes.
* MAP : Fix the Suppliers, Customers and Prospects maps being very slow with thousands of geolocated partners.
* User: adding or removing a team from the user form now updates the team subscription and the team menu entry.
* Global tracking: fixed errors in processes reusing their records after saving 20 records or more at once.

#### Account

* Account configuration: fixed the error 'No such property: size' preventing to save the accounting configuration of a company managing analytic accounting.
* Loans: added the technical foundation and data model (config, loan, schedule entities and loan validation).
* Accounting batch: fixed the cut-off leaving a partial unbalanced move when the prepaid expenses or deferred incomes account is not configured.
* Accounting batch: fixed the 'Accounting cut-off' batch for prepaid expenses and deferred incomes adding the amount of a move line booked on the opposite side (such as a discount line or a credit note line) instead of deducting it.
* Account: fixed the error when updating the status of several accounts, journals, analytic accounts or analytic journals at once.
* Accounting report: fixed the aged balance missing supplier invoices and computing wrong amounts for credit notes, foreign currency invoices and invoices with several terms.
* Invoice: fixed the amount due in company currency that stayed unchanged on a paid foreign-currency advance payment invoice.
* Reconcile: fixed the foreign exchange gap move not being reversed when unreconciling a manual reconcile between foreign currency moves without invoice.
* Invoice: fixed invoice category not being filled for advance payment invoices.
* Fixed asset: the depreciation end date is now filled from the depreciation schedule and displayed on the fixed asset form.
* Fixed asset: fixed accounting moves generated from derogatory lines not linked to the realize fixed asset lines batch.
* PFP delegation: fixed the French translations of the messages displayed when delegating the PFP validator.
* Loans: added a year-end closing batch generating accrued-interest and prepaid-insurance adjustment entries, automatically reversed on the first day of the next period.
* Account: fixed an error when saving an account after unchecking 'Analytic distribution authorized'.
* Accounting batch: fixed the analytic amounts on moves generated by the 'Accounting cut-off' batch from a move in foreign currency, they are now computed on the amount in company currency.
* Purchase/Sale order line: active analytic accounts without company are now proposed in the analytic distribution lines.
* Loans: book installments generating the accounting entry, with automatic loan lifecycle transitions and a batch to book installments up to a date.
* Demo data: the financial discount accounts 665000 and 765000 now have a VAT system so that a payment session with a financial discount can be validated.
* Invoice: fixed delivery address displaying the billing address on read-only invoices.
* Loans: added the amortization engine (3 modes), schedule generation and bidirectional simulation.
* Move: duplicating a move now relinks the copied analytic reverse and revision lines to the copied original lines, so a new analytic revision of the copy no longer reverses an already revised line twice.
* Invoice: the 'Unpaid' and 'Unpaid Due' filters now only return ventilated invoices, and the 'With Payment Rejected' filter, which always returned nothing, was removed.
* Invoice: fixed foreign exchange difference overstated by 0.01 when an invoice in currency with several invoice terms is paid term by term.
* Loans: the loan configuration is now optional and the journal and accounts remain editable while the loan is draft.
* Demo data: the bill of exchange cashing payment mode now has its accounting configuration (journal and cash account) for the company Axelor.
* Invoice: fixed the advance payments tab not displayed on a ventilated invoice with imputed advance payments.
* Loans: added a totals panel on the loan form summing the capital, interest, insurance and total amounts of the installments.
* Invoice: fixed the reconciliation of an invoice in currency with a payment in company currency, blocked in case of foreign exchange loss and leaving an inconsistent amount due.
* Fixed asset: fixed the depreciation and derogatory moves generated on disposal being dated at the end of the fiscal year instead of the disposal date.
* Doubtful customer batch: the generated doubtful customer moves are now linked to the batch, so the 'Account moves' button of the batch displays them.
* Loans: added a consistency check panel on the loan comparing the theoretical outstanding capital with the accounting balance of the borrowing debt account (164), highlighting any gap.
* Accounting export: fixed journal selection not being restricted to active journals of the export company.
* Loans: the schedule installments can now be edited directly (interest, capital, insurance) with automatic recomputation of the following installments, and a deferral feature defers a number of installments (interest capitalization and insurance options, cancellable).
* Invoice: no longer print the technical texts `Used to load InvoiceLineProc`, `Used to load InvoiceProc` and `Used to load TimesheetLineProc` at the top of the invoice report in DOC and XLS, and in PDF when a header height is set.
* Reimbursement batches: fixed supplier invoices and customer advances being reimbursed, customers still in debit being refunded, and generate reimbursements failing for every partner.
* Account configuration: added a limit on the number of reconciliations performed automatically when using excess/advance payments (e.g. at invoice ventilation), to avoid slowness on mass reconciliation.
* Payment: fixed the error message on a missing foreign exchange gain or loss account, which displayed 'Warning' instead of the company name.
* Demo data: the financial discount accounts of the account configuration are now the accounts 665000 (sale) and 765000 (purchase), which are allowed on the bank journals.
* Debt recovery: fixed the reminder level going back to the first step after the oldest invoice was paid.
* Invoice: fixed missing analytic, budget and cut-off dates on the non-deductible tax charged on the original account when several invoice lines use the same account.
* Accounting report: fixed the account type filter not being applied when printing the partner balance.
* Loans: added a deferral panel available in draft status, allowing to negociate a deferral of the first installments during the setting phase; such a deferral is baked into the schedule at validation and cannot be cancelled afterwards.
* Payment session: fixed the unbalanced or blocked payment move when a financial discount with VAT is applied.
* Invoice ventilation: other modules can now add their own processing after an invoice is ventilated.
* Invoice : fixed ventilation failing on the invoice printing because of a wrong type on the legal information column.

#### Bank Payment

* Bank reconciliation: fixed 'Reconcile to move line' applying the amounts while the bank reconciliation is still in draft.
* Payment voucher: fixed invoice terms still proposed in a new payment voucher while their payment is pending on a bank order with deferred accounting, which allowed to pay them twice.
* Bank order: the "Payment voucher" functional origin is now displayed in the header of bank orders generated from a payment voucher.
* Bank order: added the pain.001.001.09 international credit transfer export.
* Bank reconciliation: fixed a refused reconciliation being saved anyway and the previous move line keeping its reconcile number when reconciling a line again.
* Bill of exchange batch: fixed the SQL error of the customer invoice terms preview and generation when the batch has a due date.
* Accounting batch: fixed the partner credit balance reimbursement batch not generating any bank order while reporting 0 anomaly.
* Bank statement: an already imported statement no longer aborts the import of the other statements of the file, it is skipped and traced.
* Bank order: fixed SEPA files generated without a cleaned party name and with a payment label missing its last character or exceeding 140 characters.
* App check: axelor-bank-payment no longer changes the behaviour of axelor-account when the Bank Payment app is not installed.

#### Budget

* Budget: fixed spelling and grammar mistakes in the French help of the option checking the available budget on purchase orders.
* App check: the last four axelor-budget overrides now check the Budget app before changing the behaviour of axelor-account and axelor-human-resource.

#### Contract

* App check: axelor-contract, axelor-intervention and axelor-cash-management no longer change the behaviour of the modules they extend when their app is not installed.
* Contract: fixed error when terminating a contract whose current version is not ongoing.
* Contract: fixed missing cut-off dates on invoice lines generated from consumption and additional benefit lines.
* Contract: fixed an error when clicking 'Show contract' on a contract version that is not a pending amendment.

#### CRM

* Event: fixed the search filters not working from the 'My CRM events' calendar menu.

#### Fleet

* Fleet: Fix the French translation of the odometer creation button and tab.
* Fleet: Remove an unused vehicle image action.
* Fleet: fixed an error when creating a new vehicle due to a missing form initialization action.
* Fleet: Fix kilometre selection in mileage records for all languages.
* Fleet: Remove the invalid unit column from the vehicle list.

#### Helpdesk

* Ticket: fixed SLA policies defined with a priority only (no team and no ticket type) never being applied to tickets, and the number of late tickets always displayed as 0 on the client portal.

#### Human Resource

* Project template: fixed the project creation failing when the user assigned to a task template has no employee.
* Timesheet line: fixed time logged from a project or a task being proposed on the timesheet of the project's assigned user instead of the connected user.
* App check: axelor-human-resource no longer changes the behaviour of the modules it extends when its apps are not installed.

#### Maintenance

* App check: axelor-maintenance no longer changes the behaviour of axelor-production when the Maintenance app is not installed.
* Maintenance order: fixed the print button on each line of the maintenance order list having no effect.

#### Production

* Sale order: fixed slow confirmation when automatic production order generation is disabled.
* Manufacturing order: the parent product is now displayed in the multi-level planning wizard for the orders of the first level.
* Manufacturing order: added a components valuation method to value consumed components at their average price on the consumption date in real cost sheets.
* App check: axelor-production no longer changes the behaviour of the modules it extends when the Production app is not installed.
* ManufOrder: Improve form loading performance by extracting lightweight on-load services.
* Bill of materials: fixed 'Not manage stock' not set on bill of materials lines generated from sale orders and written on the component's bill of materials instead.
* Sale order: fixed an error when confirming an order with several lines to produce while automatic planning of generated manufacturing orders is enabled.
* Manufacturing order: fixed stock moves and operations of merged manufacturing orders staying planned.
* Bill of materials: fixed the missing quantity message on phases when the quantities shown are identical.
* Manufacturing order: fixed the quantity to produce being divided by the bill of materials quantity when generated from the production order wizard, a sale order in editable tree display, the calculation of requirements or stock rules.

#### Project

* Project: extracted functional blocks in ProjectManagementRepository.save() into overridable protected sub-methods.

#### Purchase

* Purchase order line: fixed the replace type price list price not applied to the unit price when the discount is included in the unit price.
* Purchase request: fixed the error displayed when emptying the product of a purchase request line.
* Call for tender: fixed duplication copying the offers and the offer import history.
* Call for tenders: fixed missing French translation of the supplier offer titles.

#### Quality

* Quality improvement: fixed the decision distribution generated file missing its extension and ignoring the printing template file name script.
* Quality: the values controlled on a control plan line are now configured on the control type, with a typed field list, instead of custom fields.
* Quality improvement: fixed the empty subject and content of the email sent for decision and action distributions.
* QI action distribution: the generated file now uses the file name script of the printing template.

#### Sale

* Configurator: fixed 'Duplicate with configurators' keeping the original product on lines whose product depends on a relational attribute.
* Sale order form: reorganized the delivery tab fields into functional groups
* Sale order: fixed title and start of pack lines missing from orders generated by the quotation split.
* Sale order: fixed the margin of foreign currency orders computed with today's exchange rate instead of the rate at the creation date.
* Turnover study: fixed the turnover by product chart splitting a product by line description and counting pack totals twice.
* Opportunity: the quotation generated from an opportunity now gets the default comments of the customer, as a quotation created directly.
* Sale order: fixed removing the global discount not resetting the discounts on sale order lines.
* Sale order : the order lines generated from a quotation no longer inherit the cumulated ordered quantity of the quotation line, the ordered quantity is only displayed on quotation lines, and the deletion of a line coming from the quotation stays blocked with a dedicated message.
* Sale order: the discount columns of the line grid can now be hidden by a view extension or a grid customization.

#### Stock

* Stock move: fixed negative stock error on non stock managed products with a tracking number.
* Stock location line: skip lines with invalid product during import.
* Stock move: fixed automatic tracking number selection (FIFO/LIFO) choosing tracking numbers in alphabetical order instead of their order of entry into stock.
* Stock location: the 'Stock locations financial data' printing now respects the 'Include out of stock products' setting of the stock location.
* Supplier arrival: added a supplier delivery date on the reception, distinct from the move date, to record the actual date the goods were delivered. The supplier on-time delivery rate is now computed from this date, falling back to the move date when it is not filled.
* Stock move: disabling the filter on available products is now taken into account on the lines already added.
* Stock move: fixed a new backorder being created each time a partially realized stock move is planned again, without cancelling the previous one.
* Tracking number: the barcode file of a tracking number created by a process is now named with the id of the tracking number instead of null.
* Inventory: added search toolbar on the inventory lines dashlet.

#### Supply Chain

* Sale order: fixed the invoicing wizard offering a timetable already invoiced by an invoice not ventilated yet, which led to invoice it twice.
* Stock move line: fixed unit price conversion error when the unit conversion uses a formula.
* Sale order line: fixed the form being marked as modified as soon as it is opened.
* Purchase: Prevent duplicate supplier invoicing between purchase orders and receipts.
* Interco: fixed the tax on quotation and purchase order lines generated from an intercompany order, which copied the tax of the source order instead of the sale or purchase tax of the company.
* Sale/Purchase order: fixed the invoiced amount of orders in a foreign currency when the exchange rate changed before invoicing.
* Stock move line: fixed the unit price being recomputed on quantity change for lines without order.
* Sale order: fixed the shipping cost line whose unit price was reset to the product price whenever the order lines changed, leaving the line inconsistent. The price is now kept, unless pricing scales are enabled with a freight carrier mode, in which case the line is fully recomputed and the user is notified.
* Views: removed the duplicate definitions of the action 'action-prod-process-method-compute-hazard-phrases' and the view 'invoice-line-form', so that the sub invoice lines panel is displayed on the invoice line form.
* Stock move: fixed purchase receipts not realized during demo data import.
* MRP: fixed sale orders generated from a quotation not being selectable in the sale orders selector.
* Sale order: the shipping cost is now deducted from the gross margin, and the margin rate and markup are recomputed accordingly.
* App check: axelor-supplychain no longer changes the behaviour of the modules it extends when the Supply Chain app is not installed.
* Timetable: fixed a ventilated refund being linked to the next timetable, which was then shown as invoiced and could no longer be invoiced for its full amount.
* Sale: the order blocked message configured on a company is now managed from the Supply Chain sale configuration instead of the company form.
* Invoice: fixed the ventilation error on an invoice line whose unit is converted into the stock move unit with a formula based on the product.
* Accounting batch: fixed customer and supplier returns being selected by the forecasted supplier/customer invoices cut-off batches.
* Sale order / Purchase order: fixed analytic distribution amounts staying at zero when selecting a product with a default analytic distribution template.
* Timetable: fixed lines marked as invoiced before their invoice was ventilated and lines that could not be invoiced again after their invoice was cancelled.

#### Talent

* Appraisal: fixed appraisal marked as sent even when no email was actually sent.
* Training: fixed missing French translation of the employee list in the mass training registration popup.
* Training session: duplicating a session now resets its status to Planned and its registrations to Requested.

#### Intervention

* Intervention: fixed the question order of a survey range holding more than twenty questions.


### Developer

#### Base

The following service interface has new methods:

- `UserService#setEmailFromPartner(User)`.
- `UserService#checkEmailUnicity(User)`.

Custom implementations of `UserService` must implement the new interface methods.

---

The 16 remaining cross-module overrides of these five low level modules now guard their
behaviour on their own app and delegate to `super` when it is off. The impact is wide because
the overridden classes are axelor-base services used by every module downstream
(`PricingGenericServiceImpl`, `PricingMetaServiceImpl`, `ProductBaseRepository`,
`ICalendarService`, `PartnerGenerateServiceImpl`, `DuplicateObjectsService`,
`AccountManagementServiceImpl`, `PeriodServiceImpl`, `MailAccountServiceBaseImpl`) plus two
axelor-crm classes overridden by axelor-sale.

Guards: `isApp("sale")` on the five sale overrides, `isApp("crm")` on the three crm ones,
`isApp("account")` on `AccountManagementServiceAccountImpl` and `PeriodServiceAccountImpl`,
`isApp("stock")` on the two stock repositories, and `isApp("recruitment")` on
`MailAccountServiceTalentImpl` (axelor-talent declares `training`, `appraisal` and
`recruitment`, and that override creates job applications from incoming mails). The existing
`appRecruitment.getApp().getActive()` condition inside that method is left untouched.

Three classes needed no guard and are now listed in
`config/app-override-guard-allowlist.txt` as justified exceptions, each bound in place of a
base class but overriding none of its methods: `ProductCategoryServiceSaleImpl`,
`MessageServiceCrmImpl` (its `createMessage(Event)` is a crm overload, the parent's
`createMessage` has another signature) and `FiscalPositionAccountServiceImpl`.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, `AppCrmService`), otherwise it comes in through the existing constructor,
or with `Beans.get(AppBaseService.class)` in the three classes that have no constructor.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.sale.service.PricingGroupSaleServiceImpl`
- `com.axelor.apps.account.service.AccountManagementServiceAccountImpl`
- `com.axelor.apps.account.service.period.PeriodServiceAccountImpl`

Their subclasses in axelor-supplychain and axelor-contract are updated accordingly
(`PricingGroupSupplyChainServiceImpl`, `PricingGroupContractServiceImpl`,
`AccountManagementContractServiceImpl`).

---

The CRM override of the duplicate merge has been replaced by an event.

`DuplicateObjectsService#removeDuplicate` now fires the `com.axelor.apps.base.service.event.DuplicateObjectsBeforeRemove` event
(original object, duplicate objects, model name) before relations are reassigned and duplicates are removed.
Observers run synchronously, in the same transaction.

`DuplicateObjectsCrmService` has been removed and is replaced by `com.axelor.apps.crm.service.observer.DuplicateObjectsCrmObserver` (priority 10).
Modules that extended `DuplicateObjectsCrmService` must now observe `DuplicateObjectsBeforeRemove` instead of overriding the service.

---

New `checkAppOverrideGuard` gradle task, to be run with `./gradlew checkAppOverrideGuard`.

It reports every Guice binding that overrides a service, a controller or a repository of a
lower module when the overriding implementation contains no `isApp(...)` call. Such an override
applies as soon as the module is deployed, even when its app is not installed.

Guard the overriding methods and delegate to `super` when the app is off:

```java
@Override
public SaleOrder computeSaleOrder(SaleOrder saleOrder) throws AxelorException {
  if (!appSupplychainService.isApp("supplychain")) {
    return super.computeSaleOrder(saleOrder);
  }
  // Supply Chain specific behaviour
  return saleOrder;
}
```

Legitimate overrides must be listed in `config/app-override-guard-allowlist.txt` with a
justification. That file also carries the 160 overrides that predate the check, grouped by
module and removed one module at a time.

The task only looks for a single `isApp(...)` occurrence per class, so it does not catch a new
unguarded override added to an already guarded class. See CONTRIBUTING.md for the full rule.

---

`AppBaseServiceImpl.isApp` now serves the app active flag from an in-memory cache
(`appActiveCache`, built with `CacheBuilder`, isolated per tenant when multi tenancy is
enabled) instead of loading the app record. The cache is cleared after commit by the new
`com.axelor.apps.base.db.repo.AppListener` entity listener, declared on `App` in
`axelor-base`.

Two consequences on the semantics of the check:

- The flag is read without flushing the persistence context, so an app installed or
  uninstalled in the current transaction is only seen by `isApp` once that transaction is
  committed. Code that installs an app and then relies on `isApp` in the same transaction
  must commit first.
- Only the `AppBaseService` / `ScriptAppService` path is cached. `AppService.isApp`
  (`axelor-studio`) still loads the app record, so a project overriding `AppService.isApp` no
  longer changes the result of the AOS app checks. Override
  `AppBaseServiceImpl.isApp` instead.

The app checks of the following classes now go through `AppBaseService` instead of
`AppService`. Their constructor signature changes, which breaks subclasses calling it:

- `com.axelor.apps.account.db.repo.PartnerAccountRepository`
- `com.axelor.apps.budget.service.move.MoveReverseServiceBudgetImpl`
- `com.axelor.apps.portal.service.ClientViewServiceImpl`
- `com.axelor.apps.hr.db.repo.PartnerHRRepository`
- `com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl`
- `com.axelor.apps.supplychain.service.saleorder.SaleOrderCopySupplychainServiceImpl`

Among them, the following also rename their injected field from `appService` to
`appBaseService`, which breaks subclasses using it:

- `com.axelor.apps.account.db.repo.PartnerAccountRepository`
- `com.axelor.apps.portal.service.ClientViewServiceImpl`
- `com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl`
- `com.axelor.apps.supplychain.service.saleorder.SaleOrderCopySupplychainServiceImpl`

#### Account

`AccountingCutOffServiceImpl#recomputeAnalyticPercentage(MoveLine)` has been removed and replaced by
`AccountingCutOffServiceImpl#addSignedAmountToCutOffMoveLine(MoveLine, BigDecimal, BigDecimal)`.
The analytic move lines of a generated cut-off move line are now computed from the netted amount of the line.

---

The depreciation end date of a fixed asset is now computed on save from its last economic
depreciation line. The following script fills it on existing fixed assets:

```sql
UPDATE account_fixed_asset fixed_asset
SET depreciation_end_date = last_depreciation.depreciation_end_date
FROM (
  SELECT fixed_asset_line.fixed_asset, MAX(fixed_asset_line.depreciation_date) AS depreciation_end_date
  FROM account_fixed_asset_line fixed_asset_line
  WHERE fixed_asset_line.fixed_asset IS NOT NULL
  GROUP BY fixed_asset_line.fixed_asset
) last_depreciation
WHERE last_depreciation.fixed_asset = fixed_asset.id;
```

---

Added ReconcileInvoiceTermComputationService as parameter for ForeignExchangeGapServiceImpl's constructor

---

`DoubtfulCustomerService.createDoubtFulCustomerMove(Move, Account, String)` and
`DoubtfulCustomerService.createDoubtFulCustomerRejectMove(MoveLine, Account, String)` now return
the generated move instead of `void`. Implementations overriding these methods must update their
return type.

---

Added `AccountConfig.excessPaymentReconcileNumberLimit` (integer, default 50). When set,
`PaymentServiceImpl.useExcessPaymentOnMoveLines` stops after that many reconciliations and
records a message traceback. `PaymentServiceImpl` constructor gained an `AccountConfigService`
parameter.

```sql
UPDATE account_account_config SET excess_payment_reconcile_number_limit = 50 WHERE excess_payment_reconcile_number_limit IS NULL;
```

---

`DebtRecoveryService.isInvoiceSetNew(DebtRecovery, LocalDate)` now also takes the invoice set of the
previous run: `isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>)`.

---

The non-deductible tax charged on the original account is now split into one move line per
invoice line, weighted by the deductible tax of each line.

The following service constructor has a new injected parameter:

- `MoveLineCreateBudgetServiceImpl`: `BudgetDistributionService`.

`MoveLineCreateServiceImpl#fillIfChargeOnOriginalAccount(Tax, Invoice, Move, MoveLine)` has been
removed, use `MoveLineCreateServiceImpl#fillNonDeductibleTaxMoveLineWithInvoiceLine(MoveLine, InvoiceLine, Company)` instead.

Added `TaxInvoiceLine#getInvoiceLineSetByTaxConfiguration()`.

`MoveLineCreateService#createMoveLineForAutoTax` has a new `Map<MoveLine, Map<String, MoveLine>> nonDeductibleTaxMoveLineMap`
parameter, holding the non-deductible tax move lines charged on the original account by charge move line.
`MoveLineTaxServiceImpl#computeMoveLineTax` has the same new parameter.

Implementations extending `MoveLineCreateBudgetServiceImpl` must accept and forward the new constructor parameter.

---

The following protected methods were removed from `PaymentSessionValidateServiceImpl`, as the
financial discount VAT lines are already generated by `MoveLineFinancialDiscountService`:

- `generateTaxMoveLines(Map)`.
- `extractTaxLinesFromFinancialDiscountLines(Move)`.
- `applyTaxes(Map)`.

Implementations overriding these methods must remove their overrides.

---

The supplychain and contract overrides of `afterVentilation` have been replaced by an event.

`WorkflowVentilationServiceImpl#afterVentilation` now fires the `com.axelor.apps.account.service.event.InvoiceAfterVentilation` event
at the end of its processing. Observers run synchronously, in the same transaction; an `AxelorException` thrown by an observer
is propagated as is and rolls back the ventilation.
The constructor of `WorkflowVentilationServiceImpl` takes a new `Event<InvoiceAfterVentilation>` parameter.

- `WorkflowVentilationServiceSupplychainImpl` has been removed. Its processing has been moved to the new
  `InvoiceVentilationSupplychainService` / `InvoiceVentilationSupplychainServiceImpl`, called by
  `InvoiceVentilationSupplychainObserver` (priority 10). The helper methods (`saleOrderProcess`, `purchaseOrderProcess`,
  `stockMoveProcess`...) are kept with the same signatures in `InvoiceVentilationSupplychainServiceImpl`.
- `WorkflowVentilationContractServiceImpl` has been removed and is replaced by `InvoiceVentilationContractObserver` (priority 20).

Modules that extended `WorkflowVentilationServiceSupplychainImpl` or `WorkflowVentilationContractServiceImpl` to override
`afterVentilation` must now observe `InvoiceAfterVentilation` instead.

#### Bank Payment

Added InvoiceTermPaymentService as parameter for PaymentVoucherConfirmServiceBankPayImpl's constructor

---

New bank order file format pain.001.001.09.xct (international credit transfer, IBAN only), with
a structured postal address and a transfer currency that can differ from the bank details
currency. The init data now also sets allowOrderCurrDiffFromBankDetails on every file format.

Existing installations must run the following migration script, which sets
allowOrderCurrDiffFromBankDetails to false on the existing file formats where it is not filled,
and creates the pain.001.001.09.xct file format when missing:

```sql
UPDATE bankpayment_bank_order_file_format
    SET allow_order_curr_diff_from_bank_details = false
    WHERE allow_order_curr_diff_from_bank_details IS NULL;

INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), '39', 'pain.001.001.09.xct',
       3, (SELECT id FROM base_currency WHERE code = 'EUR'),
       'pain.001.001.09.xct - Virement international',
       'Remise de virement international - Version 9', true, '1', true, 'structured'
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format
                  WHERE order_file_format_select = 'pain.001.001.09.xct');
```

---

- Added `checkMultipleMoveLineReconciliation(BankReconciliation)` to `BankReconciliationService`.
- Added `BankReconciliationService` as a constructor parameter of `BankReconciliationReconciliationServiceImpl`.
- Added `BankReconciliationLineUnreconciliationService` as a constructor parameter of
  `BankReconciliationLineServiceImpl`.
- `BankReconciliationLineService.reconcileBRLAndMoveLine` now unreconciles the line's previous move line.
- Removed `action-bank-reconciliation-method-check-multiple-move-line` from the action-group
  `action-group-bank-reconciliation-reconcile`.

---

BankStatementImportCheckServiceImpl: added the BankStatementDateService and TraceBackRepository constructor parameters.
BankStatementImportCheckServiceImpl: removed the isAlreadyImported(BankStatement, BankDetails, boolean) method, replaced by removeAlreadyImportedStatements(BankStatement, BankDetails).
BankStatementImportCheckServiceImpl: removed the bankStatementLineAlreadyExists(List<BankStatementLine>) method, replaced by isAlreadyImportedStatement(List<BankStatementLine>) which also compares the initial and final balance amounts.
BankStatementImportCheckService: added countSkippedStatements(BankStatement, ZonedDateTime).
BankStatementLineDeleteService: added deleteBankStatementLines(List<BankStatementLine>).

---

The 25 remaining overrides of `axelor-account` classes now guard their bank payment specific
behaviour on `isApp("bank-payment")` and delegate to `super` when the app is off. This was
the worst ratio of the suite and it reached the accounting core: `MoveCreateServiceImpl`,
`MoveReverseServiceImpl`, `InvoiceTermServiceImpl`, `PaymentSessionValidateServiceImpl`,
`PaymentSessionBillOfExchangeValidateServiceImpl`, the credit transfer batches and the
`InvoicePaymentController`, so a company doing accounting without the Bank Payment app was
still running bank payment code.

The check is done with the app service already injected in the class when there is one
(`AppBankPaymentService`, `AppAccountService`, `AppBaseService`), otherwise `AppBaseService`
comes in through the existing constructor. The classes with no constructor read it with
`Beans.get(AppBaseService.class)`.

`PaymentScheduleLineBankPaymentServiceImpl` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`PaymentScheduleLineServiceImpl` (axelor-account) but overrides none of its methods, it only
adds the rejection methods of `PaymentScheduleLineBankPaymentService`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.bankpayment.service.invoice.payment.InvoicePaymentValidateServiceBankPayImpl`
- `com.axelor.apps.bankpayment.service.InvoiceTermFilterBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.moveline.MoveLineGroupBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.move.MoveGroupOnChangeServiceBankPaymentImpl`
- `com.axelor.apps.bankpayment.service.moveline.MoveLineMassEntryRecordBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.move.MoveReverseServiceBankPaymentImpl`
- `com.axelor.apps.bankpayment.service.PaymentSessionBillOfExchangeValidateBankPaymentServiceImpl`

`MoveReverseServiceBankPaymentImpl` now holds the `appBaseService` field, so
`com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl` no longer declares its own
and passes the service to `super` instead.

#### Budget

`axelor-budget` was already the best covered module of the suite, with 19 of its 23
cross-module overrides guarded on `isApp("budget")`. The four that were left now carry the
same guard and delegate to `super` when the app is off:

- `MoveValidateBudgetServiceImpl.accounting` was computing the budget distribution of every
  move before accounting it;
- `MoveLineCreateBudgetServiceImpl.fillMoveLineWithInvoiceLine` was copying the budget fields
  and distributions of the invoice line onto every move line;
- `MoveLineConsolidateBudgetServiceImpl.consolidateMoveLine` was merging the budget
  distributions of consolidated move lines;
- `MoveGroupBudgetServiceImpl.checkBeforeSave` was validating the budget dates of every move
  on save, and could block a save with a budget error on a base without the Budget app.

The check uses the `appBaseService` already inherited from the overridden service where there
is one, and the module's own `AppBudgetService` — the service the other 19 guards use — where
nothing was available.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.budget.service.move.MoveLineConsolidateBudgetServiceImpl`
- `com.axelor.apps.budget.service.move.MoveGroupBudgetServiceImpl`

This is the last sweep of #117722: the `KNOWN DEBT - axelor-budget` section disappears from
`config/app-override-guard-allowlist.txt`, and once #117724 to #117730 are merged the file
carries nothing but the justified exceptions of those tickets.

#### Contract

The 10 remaining cross-module overrides of these three modules now guard their behaviour on
their own app and delegate to `super` when it is off:

- `isApp("contract")` on the eight overrides of `axelor-supplychain` and `axelor-account`
  (`AnalyticMoveLineContractServiceImpl`, `InvoiceLineAnalyticContractServiceImpl`,
  `WorkflowCancelServiceContractImpl`, `PricingGroupContractServiceImpl`,
  `AccountManagementContractServiceImpl`, `SaleOrderInvoiceContractServiceImpl`,
  `PurchaseOrderInvoiceContractServiceImpl`, `AnalyticMoveLineParentContractServiceImpl`);
- `isApp("intervention")` on `ContractInterventionServiceImpl`, which overrides
  `ContractServiceImpl` of axelor-contract;
- `isApp("cash-management")` on `OpportunitySaleOrderCashManagementServiceImpl`.

Two of them were changing accounting behaviour outside their own perimeter:
`AccountManagementContractServiceImpl.getProductAccount` returned no account at all for the
year end bonus product, and the two `mergeInvoice` overrides were writing the contract set on
every merged invoice.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, `AppAccountService`, `AppSupplychainService`), otherwise `AppBaseService`
comes in through the existing constructor.

Nothing is allowlisted for these three modules: their `KNOWN DEBT` sections disappear from
`config/app-override-guard-allowlist.txt`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.contract.service.AccountManagementContractServiceImpl`
- `com.axelor.apps.contract.service.WorkflowCancelServiceContractImpl`
- `com.axelor.apps.contract.service.pricing.PricingGroupContractServiceImpl`
- `com.axelor.apps.contract.service.AnalyticMoveLineParentContractServiceImpl`

#### Fleet

```sql
DELETE FROM meta_action WHERE name = 'action-method-set-image-in-vehicle';
```

#### Human Resource

The 14 remaining cross-module overrides of `axelor-human-resource` now guard their HR specific
behaviour on `isApp(...)` and delegate to `super` when the app is off. The module declares
four apps (`employee`, `expense`, `timesheet`, `leave`) where `expense`, `timesheet` and
`leave` all depend on `employee`, so the guard uses the app that owns the added behaviour:

- `isApp("expense")` for the overrides of `axelor-account` and `axelor-bank-payment` that
  branch on `Move.expense` / `Expense`: `BatchCreditTransferExpensePaymentHR`,
  `BankOrderLineOriginServiceHRImpl`, `MoveValidateHRServiceImpl`, `MoveLineTaxHRServiceImpl`,
  `ReconcileCheckServiceHRImpl`, `AnalyticMoveLineGenerateRealServiceHrImpl`.
- `isApp("employee")` for the overrides driven by the employee link: `UserHRRepository`,
  `PartnerHRRepository`, `PartnerConvertHRServiceImpl`, and the three overrides of
  `axelor-project` (`ProjectDashboardHRServiceImpl`, `ProjectActivityDashboardServiceHRImpl`,
  `TaskTemplateHrServiceImpl`), consistent with `ProjectHRRepository` and
  `ProjectTaskHRRepository` which already guard on that app.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, own or inherited), otherwise it comes in through the existing constructor.
The classes with no constructor read it with `Beans.get(AppBaseService.class)`.

`AccountConfigHRService` and `PublicHolidayHrServiceImpl` needed no guard and are listed in
`config/app-override-guard-allowlist.txt` as justified exceptions: both are bound in place of
a class of a lower module but override none of its methods. `AccountConfigHRService` only adds
the expense account getters, and `PublicHolidayHrServiceImpl.checkPublicHolidayDay(LocalDate,
Employee)` is an overload declared by `PublicHolidayHrService`, not an override of
`PublicHolidayServiceImpl.checkPublicHolidayDay(LocalDate, EventsPlanning)`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.hr.service.PartnerConvertHRServiceImpl`
- `com.axelor.apps.hr.service.bankorder.BankOrderLineOriginServiceHRImpl`
- `com.axelor.apps.hr.service.ReconcileCheckServiceHRImpl`

#### Maintenance

The 9 overrides of `axelor-production` now guard their maintenance specific behaviour on
`isApp("maintenance")` and delegate to `super` when the app is off. Until now none of them
carried a guard, so maintenance behaviour was injected into every manufacturing order, bill of
material, cost sheet and MRP process as soon as the module was deployed.

Most of these overrides already branched on `ManufOrder.typeSelect == TYPE_MAINTENANCE` before
falling back to `super`; the guard now short circuits them one level earlier, so a manufacturing
order of that type left over from a deactivated app no longer takes the maintenance path.

`CostSheetServiceMaintenanceImpl` carries the check in its two `isMaintenance(...)` helpers,
which every one of its eight overrides already goes through.

The check is done with the `appBaseService` already inherited from the overridden production
service when there is one, otherwise it comes in through the existing constructor
(`OperationOrderStockMoveServiceMaintenanceImpl`) or is read with
`Beans.get(AppBaseService.class)` in the two classes that have no constructor
(`BillOfMaterialComputeNameServiceMaintenanceImpl`, `ProductionBatchMaintenanceService`).

`BillOfMaterialServiceMaintenanceImpl` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`BillOfMaterialService` (axelor-production) but overrides none of its methods, `getFileName` and
`getReportLink` being declared by `BillOfMaterialMaintenanceService` only.

`com.axelor.apps.maintenance.service.OperationOrderStockMoveServiceMaintenanceImpl` gets a new
constructor parameter, which breaks subclasses calling it.

#### Production

SaleOrderConfirmProductionServiceImpl: the ProductionOrderSaleOrderService constructor parameter is now a Provider<ProductionOrderSaleOrderService>.
ProductionOrderSaleOrderMOGenerationServiceImpl: removed the unused ManufOrderService constructor parameter.

---

A new `ConsumedStockMoveLineValuationService` values consumed stock move lines at the WAP
price recorded when they were realized, or at their company unit price if none was recorded.
It is used by both the real cost sheet and the manufacturing order material cost.

The constructors of the following classes have a new `ConsumedStockMoveLineValuationService`
parameter:
- `CostSheetServiceImpl`
- `ManufOrderCostServiceImpl`

---

The 29 remaining cross-module overrides of `axelor-production` now guard their production
specific behaviour on `isApp("production")` and delegate to `super` when the app is off.
Among them the five overrides of `axelor-quality` services, which were applying production
behaviour (manufacturing order, operation order, production process line) to the quality
module on a base where Production is not installed.

The check is done with the app service already injected in the class when there is one
(`AppProductionService`, `AppBaseService`, `AppSaleService`, `AppPurchaseService`,
`AppSupplychainService`), otherwise `AppBaseService` comes in through the existing
constructor. The five repositories, which have no constructor, read it with
`Beans.get(AppBaseService.class)` the way they already fetch their other collaborators.

`StockConfigProductionService` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`StockConfigService` (axelor-stock) but overrides none of its methods, it only adds the
production stock location getters.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.production.service.SaleOrderLineOnSaleSupplyChangeServiceProductionImpl`
- `com.axelor.apps.production.service.TrackingNumberCompanyProductionServiceImpl`
- `com.axelor.apps.production.service.configurator.ConfiguratorCheckServiceProductionImpl`
- `com.axelor.apps.production.service.SaleOrderLineComputeQtyProductionServiceImpl`
- `com.axelor.apps.production.service.QualityImprovementUpdateProductionServiceImpl`
- `com.axelor.apps.production.rest.QualityImprovementParseProductionServiceImpl`
- `com.axelor.apps.production.service.ControlEntryProductionServiceImpl`

---

Added `AppProductionService` as a constructor parameter of `ProdProcessService`.

#### Quality

ControlEntryPlanLine.planAttrs and ControlEntryPlanLine.entryAttrs (json custom field containers)
are removed. A field controlled by a control type is defined by the new entity ControlTypeField
(name, code, typeSelect, valueSet, isRequired) and attached to its control type by the new
entity ControlTypeFieldLine, which carries the order of the field and the side it is used on:
a reference field through planControlType, a measured one through entryControlType. A control
type therefore exposes ControlType.planFieldLineList and ControlType.entryFieldLineList, and the
same field can be reused by several control types with a different rank in each. Values are
stored in the new entity ControlTypeFieldValue, reachable through
ControlEntryPlanLine.planValueList (reference values of a control plan line) and
ControlEntryPlanLine.entryValueList (values measured on a control entry sample line).

Reference values are no longer duplicated on the control entry sample lines: an entry line reads
them through controlPlanLine.planValueList, which is what the "Targets" dashlet of the control
entry sample line form displays.

Conformity formulas must be rewritten: $planAttrs.<field> becomes plan.<code> and
$entryAttrs.<field> becomes entry.<code>, where <code> is ControlTypeField.code. A decimal field
yields a BigDecimal, a text field a String, a boolean field a Boolean and a selection field a
CharacteristicProperty record.

ControlEntryPlanLineServiceImpl and ControlEntryPlanLineManagementRepository have new constructor
arguments. QualityExceptionMessage.EVAL_FORMULA_NULL_FIELDS is replaced by
QualityExceptionMessage.EVAL_FORMULA_ERROR and CONTROL_TYPE_FIELD_VALUE_REQUIRED.

The MetaJsonField init data of the quality module (quality_controlEntryPlanLineMetaJsonField.csv)
is removed and replaced by quality_controlTypeField.csv, quality_controlTypeFieldLine.csv and
quality_characteristicProperty.csv.
Existing installations must run the migration script of RM#117699 before starting the
application.

Creating the control entry samples writes one row per measured value, that is samples x control
plan lines x measure fields of the control type. Measured on PostgreSQL at about 1.3 ms per
value: under a second for a usual control plan, around 30 s for an extreme one (20 samples x 30
lines x 40 measure fields = 24 000 values). The cost is the per row ORM insert, so enabling
hibernate.jdbc.batch_size only saves about 10%.

#### Sale

Replaced `addEndOfPackLines(SaleOrder, SaleOrder)` by `addNonStandardLines(SaleOrder, SaleOrder)` in
`SaleOrderSplitServiceImpl`.

---

Added SaleOrderLineComputeService as parameter in SaleOrderGlobalDiscountServiceImpl's constructor

#### Stock

The `StockLocation` report has a new `IncludeOutOfStock` parameter, filled by two new
`BirtTemplateParameter` rows in the stock data-init (templates `StockLocation PDF` and
`StockLocation XLSX`). Data-init is not replayed on an existing database: until the rows exist,
the printing keeps its previous behavior (all lines). On an existing database, run:

```sql
INSERT INTO base_birt_template_parameter (id, version, name, type, value, birt_template, import_id)
SELECT nextval('base_birt_template_parameter_seq'), 0, 'IncludeOutOfStock', 'boolean',
       '${hasVariable(''IncludeOutOfStock'')?IncludeOutOfStock:stockLocation?.includeOutOfStock}',
       t.id, CASE t.import_id WHEN '27' THEN '740' ELSE '745' END
FROM base_birt_template t
WHERE t.import_id IN ('27', '123')
  AND NOT EXISTS (SELECT 1 FROM base_birt_template_parameter p
                  WHERE p.birt_template = t.id AND p.name = 'IncludeOutOfStock');
```

---

Added the `supplierDeliveryDate` date field to `StockMove`.

-- Script
ALTER TABLE stock_stock_move ADD COLUMN supplier_delivery_date date;

---

- Added `getBackorder(StockMove)` to `StockMoveService`.
- Added `action-stock-move-method-check-backorder-before-plan` to the action-group
  `action-group-stock-stockmove-plan-click`.

#### Supply Chain

The analytic axis accounts of sale and purchase order lines are now filled when the analytic
distribution is computed instead of on form load. Existing lines with analytic move lines but empty
axis accounts keep them empty, and so do the invoice lines generated from them. The following script
fills the axis accounts of these lines, using the same rule as the application (an axis gets its
analytic account only when it has a single analytic move line at 100%). Please check data before
applying.

```sql
WITH RECURSIVE sol_company AS (
  SELECT sol.id, so.company
  FROM sale_sale_order_line sol
  JOIN sale_sale_order so ON so.id = sol.sale_order
  UNION ALL
  SELECT child.id, parent.company
  FROM sale_sale_order_line child
  JOIN sol_company parent ON parent.id = child.parent_sale_order_line
  WHERE child.sale_order IS NULL
),
axis_account AS (
  SELECT aml.sale_order_line AS line_id, abc.sequence, MIN(aml.analytic_account) AS analytic_account
  FROM account_analytic_move_line aml
  JOIN sol_company sc ON sc.id = aml.sale_order_line
  JOIN account_account_config ac ON ac.company = sc.company
  JOIN account_analytic_axis_by_company abc
    ON abc.account_config = ac.id AND abc.analytic_axis = aml.analytic_axis
  GROUP BY aml.sale_order_line, abc.sequence
  HAVING COUNT(*) = 1 AND MIN(aml.percentage) = 100
)
UPDATE sale_sale_order_line sol
SET axis1analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 1),
    axis2analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 2),
    axis3analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 3),
    axis4analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 4),
    axis5analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 5)
WHERE sol.id IN (SELECT line_id FROM axis_account)
  AND sol.axis1analytic_account IS NULL
  AND sol.axis2analytic_account IS NULL
  AND sol.axis3analytic_account IS NULL
  AND sol.axis4analytic_account IS NULL
  AND sol.axis5analytic_account IS NULL;

WITH axis_account AS (
  SELECT aml.purchase_order_line AS line_id, abc.sequence, MIN(aml.analytic_account) AS analytic_account
  FROM account_analytic_move_line aml
  JOIN purchase_purchase_order_line pol ON pol.id = aml.purchase_order_line
  JOIN purchase_purchase_order po ON po.id = pol.purchase_order
  JOIN account_account_config ac ON ac.company = po.company
  JOIN account_analytic_axis_by_company abc
    ON abc.account_config = ac.id AND abc.analytic_axis = aml.analytic_axis
  GROUP BY aml.purchase_order_line, abc.sequence
  HAVING COUNT(*) = 1 AND MIN(aml.percentage) = 100
)
UPDATE purchase_purchase_order_line pol
SET axis1analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 1),
    axis2analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 2),
    axis3analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 3),
    axis4analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 4),
    axis5analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 5)
WHERE pol.id IN (SELECT line_id FROM axis_account)
  AND pol.axis1analytic_account IS NULL
  AND pol.axis2analytic_account IS NULL
  AND pol.axis3analytic_account IS NULL
  AND pol.axis4analytic_account IS NULL
  AND pol.axis5analytic_account IS NULL;
```

---

The following service interfaces have new methods:

- `PurchaseOrderInvoiceService#checkInvoiceLineQuantities(Invoice)`.
- `StockMoveInvoiceService#updatePurchaseOrderStockMoveInvoicing(PurchaseOrder)`.

The following service constructors have new injected parameters:

- `PurchaseOrderInvoiceServiceImpl`, `PurchaseOrderInvoiceContractServiceImpl`, and `PurchaseOrderInvoiceBudgetServiceImpl`: `UnitConversionService` and `AppBaseService`.
- `StockMoveInvoiceServiceImpl` and `StockMoveInvoiceBudgetServiceImpl`: `StockMoveRepository`.
- `StockMoveMultiInvoiceServiceImpl`: `PurchaseOrderInvoiceService`.

Custom implementations must implement the new interface methods. Implementations extending the
listed classes must also accept and forward the new constructor parameters.

---

`SaleOrderInvoiceServiceImpl.getAmountVentilated` and
`PurchaseOrderInvoiceServiceImpl.getAmountVentilated` now return the amount in the order currency
instead of the company currency.

---

`ShippingAbstractService#updateLineAndComputeOrder(ShippableOrder, Product)` now returns a `String`
(a message to display, or `null`) instead of `void`. Classes overriding it must update their signature.

---

The view 'invoice-line-form' of the supplychain module is now an extension with the id
'supplychain-invoice-line-form', and the duplicate declaration of the action
'action-prod-process-method-compute-hazard-phrases' is removed. The following script removes the
records that may have been stored for these duplicates. Restart the application or restore all
views afterwards so that the invoice line form is computed again.

```sql
DELETE FROM meta_view
WHERE name = 'invoice-line-form'
  AND module = 'axelor-supplychain'
  AND xml_id IS NULL;

DELETE FROM meta_action duplicate
USING meta_action original
WHERE duplicate.name = 'action-prod-process-method-compute-hazard-phrases'
  AND original.name = duplicate.name
  AND original.id < duplicate.id;
```

---

Copied sale order lines, such as the lines of an order generated from a quotation, had an empty
delivered quantity. The following script sets it to 0 on existing lines.

```sql
UPDATE sale_sale_order_line SET delivered_qty = 0 WHERE delivered_qty IS NULL;
```

---

The 53 remaining cross-module overrides of `axelor-supplychain` now guard their
supplychain specific behaviour on `isApp("supplychain")` and delegate to `super` when the
app is off. The check is done with the app service already injected in the class when
there is one (`AppSupplychainService`, `AppBaseService`, `AppAccountService`,
`AppSaleService`, `AppPurchaseService`), otherwise `AppBaseService` is injected.

Five classes needed no guard and are now listed in
`config/app-override-guard-allowlist.txt` as justified exceptions: they are bound in place
of a class of a lower module but override none of its methods, they only add the methods of
their own supplychain interface (`AdvancePaymentServiceSupplychainImpl`,
`StockLocationUtilsServiceSupplychainImpl`, `AccountingCutOffSupplyChainServiceImpl`,
`PartnerSupplychainServiceImpl`, `PartnerLinkSupplychainServiceImpl`).

The following classes get a new constructor parameter, which breaks subclasses calling
their constructor:

- `com.axelor.apps.supplychain.service.workflow.WorkflowCancelServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.StockHistoryServiceSupplyChainImpl`
- `com.axelor.apps.supplychain.service.invoice.InvoiceMergingServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.batch.SaleBatchSupplyChainService`
- `com.axelor.apps.supplychain.service.cartline.CartLineProductSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.cart.CartResetSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.ConfiguratorCheckServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.TrackingNumberCompanySupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.pricing.PricingGroupSupplyChainServiceImpl`
- `com.axelor.apps.supplychain.service.analytic.AnalyticMoveLineParentSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.PurchaseOrderLineTaxComputeSupplychainServiceImp`
- `com.axelor.apps.supplychain.db.repo.SaleOrderSupplychainRepository`
- `com.axelor.apps.supplychain.db.repo.LogisticalFormSupplychainRepository`

These ones had no constructor and now have one, which breaks subclasses too:

- `com.axelor.apps.supplychain.service.purchaseorderline.view.PurchaseOrderLineViewServiceSupplychainImpl`
- `com.axelor.apps.supplychain.rest.StockProductRestServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.StockMoveCurrencyServiceSupplychainImpl`

`SaleOrderSupplychainRepository` and `LogisticalFormSupplychainRepository` take the service
through their existing constructor, which breaks their subclasses too. The four
repositories that have no constructor read the check through
`Beans.get(AppBaseService.class)`, the way they already fetch their other collaborators, so
they gain neither a field nor a constructor.

---

The `orderBloquedMessage` field has been moved from `Company` (owned by `axelor-sale`) to
`SaleConfig` (now owned by `axelor-supplychain`) and renamed to `orderBlockedMessage`. It is
no longer displayed on the company form and is now available on the sale configuration form,
in the customer credit panel.

`AccountingSituationSupplychainServiceImpl.checkExceededUsedCredit` now reads the message
from `company.getSaleConfig().getOrderBlockedMessage()` instead of
`company.getOrderBloquedMessage()`.

This is a destructive database change: the `base_company.order_bloqued_message` column is
dropped and its data is moved to `sale_sale_config.order_blocked_message`. Run the following
migration before dropping the column, and validate it against your data before applying to
production:

```sql
ALTER TABLE sale_sale_config ADD COLUMN IF NOT EXISTS order_blocked_message text;

UPDATE sale_sale_config sc
SET order_blocked_message = c.order_bloqued_message
FROM base_company c
WHERE c.id = sc.company
  AND c.order_bloqued_message IS NOT NULL;

ALTER TABLE base_company DROP COLUMN IF EXISTS order_bloqued_message;
```

---

Added updateAnalyticMoveLineAmounts(AnalyticLineModel) to AnalyticLineModelService.
PurchaseOrderLineServiceSupplyChainImpl.compute(PurchaseOrderLine, PurchaseOrder) and SaleOrderLineComputeSupplychainServiceImpl.computeValues(SaleOrder, SaleOrderLine) now call it after computing the totals.

---

Script to fix existing timetable lines:

```sql
UPDATE supplychain_timetable t SET invoiced = false
FROM account_invoice i
WHERE t.invoice = i.id AND t.invoiced = true AND i.status_select IN (1, 2);

UPDATE supplychain_timetable t SET invoiced = false, invoice = NULL
FROM account_invoice i
WHERE t.invoice = i.id AND i.status_select = 4;
```

#### Talent

AppraisalService:
- send(Appraisal): now throws AxelorException when no message template is configured for appraisals; the appraisal is only set to sent when the email is actually sent.
- createAppraisals(Appraisal, Set<Employee>, Boolean): now throws AxelorException.

## [9.2.0] (2026-10-30)

### Features

#### Base
* Contact: allowed a contact to be linked to several companies, each with its own email, phones, function and roles, one of them being the main company.
* Partner: allowed fetching company data from the Sirene API by SIREN number in addition to SIRET, using the head office information.

#### Account
* Loans: added loan management:
  * loan configuration and loans with their schedule, amortization engine (3 modes) and bidirectional simulation;
  * installment booking generating the accounting entry, with automatic loan lifecycle transitions and a batch to book installments up to a date;
  * year-end closing batch generating accrued-interest and prepaid-insurance entries, reversed on the first day of the next period;
  * installments editable directly with recomputation of the following ones, and deferral of installments (also negotiable in draft);
  * totals panel and consistency check between the outstanding capital and the borrowing debt account (164).
* Account configuration: added a limit on the number of automatic reconciliations when using excess or advance payments, to avoid slowness on mass reconciliation.
* Supplier invoice: added the original invoice document, required for validation depending on the accounting configuration and digitally signed when a certificate is configured.
* Invoices, orders, opportunities, contracts and global budgets: added a summary bar on grid views showing the totals of the selected records and of all filtered records.
* Move line: added a button to open the related invoice from the move line list and form, shown only when the move comes from an invoice.
* Invoice: added a button next to the accounting move field to open the move directly.
* Payment mode: allowed grouping the bank deposit moves of value for collection payments by payment voucher, by partner or globally to ease bank reconciliation.
* Analytic distribution: filtered the selectable analytic distribution templates according to the analytic rules of the line accounting account.

#### Bank Payment
* Bank reconciliation: allowed reconciling a debit and a credit accounting entry together from the entries to reconcile, and displaying the entries already reconciled on the period.
* Payment voucher: confirming a payment voucher with a payment mode generating bank orders now creates its bank order, cancelled with the voucher.
* Bill of exchange batch: allowed processing customer invoice terms, for the accounting, the billing and the bank order generation steps.
* Bank reconciliation: allowed reconciling several bank statement lines with a single move line, fully or partially, with a reconciliation number.

#### Human Resource
* Expense: added an analytic accounting panel listing the analytic lines of the expense, and recomputed the analytic distribution when the template changes.
* Leave request: added an API endpoint to return a refused or canceled leave request to draft, with the same status check as the form button.
* Expense line: the analytic distribution template now comes from the employee, or from the product when the employee has none, and is displayed on the line.

#### Mobile Settings
* Mobile settings: added the configuration of the Team application for the mobile app.

#### Purchase
* Purchase order: added supplier reminders by email for overdue purchase order lines, sent from the order or its lines, or automatically by a new purchase batch.

#### Sale
* Sale order line: allowed entering the product from the customer catalog reference, which is kept on the generated stock move and invoice lines and printed on their documents.
* Sale order: added the eco-tax on sale order lines, filled from the product, printed on the sale order and copied to the invoice lines.

#### Supply Chain
* Supplier dispute: added the management of supplier disputes, opened from receptions, invoices, contracts or quality improvements, followed through a workflow and measured in the supplier score.
* Purchase order line: added the tracking of supplier acknowledgements of receipt, whose confirmed dates and quantities feed the estimated receipt date and the cash forecast.
* Supplier: added a supplier score computed from on-time delivery, reception conformity and open quality improvements, with a periodic history batch.
* Invoice: added a panel listing the originating sale or purchase orders, each of which can be opened in a new tab.
* Purchase order: timetables now track their invoiced amount, are marked invoiced only once fully invoiced on ventilation, and warn when the remaining amount is negative.

#### Stock
* Supplier arrival: added a supplier delivery date on the reception, used to compute the supplier on-time delivery rate.
* Product: clicking a point of the stock chart now opens the stock move lines of that location and date.

#### Production
* Cost sheet: consumed components can now be valued at their average price on the consumption date in real cost sheets.
* Manufacturing order: added a real cost panel detailing material, labor, machine and subcontracting costs compared with the theoretical cost.
* Manufacturing order: added a configurable final control conformity check when finishing an order and the printing of the conformity declaration; non-compliant receptions can be sent to quarantine.

#### Quality
* Supplier score: added a gravity-weighted non-conformity rate, a quality score and its trend, and required the gravity to close a quality improvement linked to a supplier.
* Control entry: pre-filled the quality improvement created from a control entry, warned when one is already open and listed the linked quality improvements.
* Control entry: added a button to create a control entry from a manufacturing operation and a stock move line, opening the existing draft or in-progress entries instead when there are some.
* Quality API: added an endpoint to save the measured values of a control entry sample line and check its conformity.

#### Contract
* Contract: added 'Start of pack' and 'End of pack' lines to group contract lines, with optional pack sub-total and hidden unit amounts, carried over to invoices and orders.
* Contract: added a Customer amendments menu listing customer contract versions, with a button to set the selected draft amendments to waiting.

#### Budget
* Budget: allowed imputing a budget on the child accounts of its accounts, through the budget key.

#### Project
* Project task: added a batch notifying assignees of their overdue and upcoming tasks, with optional reminders, run daily by default.

### Changes

#### Base
* Product: moved the characteristics to the Quality panel.
* App check: a module no longer changes the behaviour of the modules it extends when its own app is not installed, and a build check enforces it.
* App check: the app checks no longer query the database on each call.
* Duplicate objects: other modules can now add their own processing when merging duplicate records.
* Address: the town name is now the mandatory field of address templates and is printed in the formatted address, the city being optional.
* Base app configuration: rearranged the fields into themed sections (general, partner, addresses, decimals/units, sales, products, emails, technical maintenance).
* Menus: removed the intermediate menus containing a single entry for territories, LCR bank orders and the supplier map.

#### Account
* Invoice ventilation: other modules can now add their own processing after an invoice is ventilated.
* Accounting report: merged the standard and custom accounting report menus into one, the companies field now handling both single and multi-company reports.
* Payment voucher: cancelling a payment voucher now removes it from its non-validated deposit slip and recomputes the slip totals, and is blocked once the slip is validated.
* Cheque deposit slip: added the payment reference and page numbers to the printing, removed the currency column and renamed the payer column to bank name.
* Accounting export: separated export types from report types, the export types menu now only offering the export formats.
* Account: displayed a warning when disabling 'Use for partner balance' on an account whose move lines already have invoice terms.
* Move line: displayed an error pop-up explaining why the reconciliation of the selected move lines failed instead of a generic message.
* Invoice merge: allowed merging draft and validated invoices and credit notes, and rejected ventilated ones with an explicit message listing them.
* Move line: moved the button opening the move next to the move field of the move line form, and removed it when the line is opened from its move.
* Invoice term: renamed the 'Terms list' menu to 'Invoice terms'.

#### Bank Payment
* Bank order: the 'Payment voucher' functional origin is now displayed on bank orders generated from a payment voucher.
* Bank reconciliation: added help texts explaining each balance shown at the bottom of the bank reconciliation form.
* Bank statement: added the totals of debit, credit and amount remaining to reconcile in the bank statement lines list.

#### Human Resource
* Project: improved the performance of saving a project with a large number of planning times.
* Employee: reworked the form layout, replacing the side panel with a General information tab grouping photo, identity, contact and personal details.

#### Purchase
* Purchase request: the supplier is now asked in the generation wizard when missing, and requests become purchased only once their purchase order is validated.

#### Sale
* Sale order: reorganized the delivery tab fields into functional groups.

#### Supply Chain
* Sale configuration: the order blocked message is now managed from the sale configuration instead of the company form.
* Sale order: timetable invoicing now invoices only the remaining amount, blocks exceeding the order total, and allows re-invoicing once the previous invoice is ventilated or canceled.

#### Stock
* Inventory: added the search toolbar on the inventory lines dashlet.

#### Production
* Manufacturing order: improved the form loading performance.
* Manufacturing order: the parent product is now displayed in the multi-level planning for the orders of the first level.
* Manufacturing order: simplified multi-level planning into a single popup listing the sub-orders to plan, and grouped multi-level fields in a dedicated panel.
* Production app configuration: rearranged the fields into tabs, with company configurations shown separately.

#### Quality
* Control type: the values controlled on a control plan line are now configured on the control type, with a typed field list, instead of custom fields.
* Control type field: prevented the deletion of a control type field still used by a control type, with an error listing the control types concerned.

#### Project
* Project: the functional blocks of the project save can now be overridden separately.
* Project task: improved the performance of progress updates on large task trees.

### Fixes

#### Base
* Company: removed the 255-character limit on the legal information.
* Batch: fixed the slowness when opening, saving or copying a batch configuration having a large number of executions.

#### Account
* Invoice: fixed ventilation failing on the invoice printing because of a wrong type on the legal information column.
* Analytic move line query: fixed the reverse of all filtered analytic move lines using too much memory or never ending on large volumes.
* Move line: fixed excessive memory use when computing the debit, credit and remaining amount totals of the move line list.

#### Bank Payment
* Bank reconciliation: fixed 'Reconcile to move line' applying the amounts while the bank reconciliation is still in draft.
* Bill of exchange batch: fixed the SQL error of the customer invoice terms preview and generation when the batch has a due date.
* Payment voucher: fixed invoice terms still proposed in a new payment voucher while their payment is pending on a bank order with deferred accounting, which allowed to pay them twice.

#### Human Resource
* Employee: fixed the display of the main employment contract, now shown as a summary of pay company, executive status, employment and department.

#### Supply Chain
* Sale order: fixed the invoicing wizard offering a timetable already invoiced by an invoice not ventilated yet, which led to invoice it twice.
* Timetable: fixed a ventilated refund being linked to the next timetable, which was then shown as invoiced and could no longer be invoiced for its full amount.
* MRP: fixed the forecasts of products excluded from MRP, directly or by their category or family, being taken into account.
* Internal stock move: fixed service products being selectable on internal stock move lines.

#### Budget
* Global budget: fixed archiving a global budget so that it is really archived and no longer listed with active budgets.

### Developer

#### Base

New `checkAppOverrideGuard` gradle task, to be run with `./gradlew checkAppOverrideGuard`.

It reports every Guice binding that overrides a service, a controller or a repository of a
lower module when the overriding implementation contains no `isApp(...)` call. Such an override
applies as soon as the module is deployed, even when its app is not installed.

Guard the overriding methods and delegate to `super` when the app is off:

```java
@Override
public SaleOrder computeSaleOrder(SaleOrder saleOrder) throws AxelorException {
  if (!appSupplychainService.isApp("supplychain")) {
    return super.computeSaleOrder(saleOrder);
  }
  // Supply Chain specific behaviour
  return saleOrder;
}
```

Legitimate overrides must be listed in `config/app-override-guard-allowlist.txt` with a
justification. That file also carries the 160 overrides that predate the check, grouped by
module and removed one module at a time.

The task only looks for a single `isApp(...)` occurrence per class, so it does not catch a new
unguarded override added to an already guarded class. See CONTRIBUTING.md for the full rule.

---

The 16 remaining cross-module overrides of `axelor-sale`, `axelor-crm`, `axelor-account`,
`axelor-stock` and `axelor-talent` now guard their behaviour on their own app and delegate to
`super` when it is off. The impact is wide because the overridden classes are axelor-base
services used by every module downstream
(`PricingGenericServiceImpl`, `PricingMetaServiceImpl`, `ProductBaseRepository`,
`ICalendarService`, `PartnerGenerateServiceImpl`, `DuplicateObjectsService`,
`AccountManagementServiceImpl`, `PeriodServiceImpl`, `MailAccountServiceBaseImpl`) plus two
axelor-crm classes overridden by axelor-sale.

Guards: `isApp("sale")` on the five sale overrides, `isApp("crm")` on the three crm ones,
`isApp("account")` on `AccountManagementServiceAccountImpl` and `PeriodServiceAccountImpl`,
`isApp("stock")` on the two stock repositories, and `isApp("recruitment")` on
`MailAccountServiceTalentImpl` (axelor-talent declares `training`, `appraisal` and
`recruitment`, and that override creates job applications from incoming mails). The existing
`appRecruitment.getApp().getActive()` condition inside that method is left untouched.

Three classes needed no guard and are now listed in
`config/app-override-guard-allowlist.txt` as justified exceptions, each bound in place of a
base class but overriding none of its methods: `ProductCategoryServiceSaleImpl`,
`MessageServiceCrmImpl` (its `createMessage(Event)` is a crm overload, the parent's
`createMessage` has another signature) and `FiscalPositionAccountServiceImpl`.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, `AppCrmService`), otherwise it comes in through the existing constructor,
or with `Beans.get(AppBaseService.class)` in the three classes that have no constructor.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.sale.service.PricingGroupSaleServiceImpl`
- `com.axelor.apps.account.service.AccountManagementServiceAccountImpl`
- `com.axelor.apps.account.service.period.PeriodServiceAccountImpl`

Their subclasses in axelor-supplychain and axelor-contract are updated accordingly
(`PricingGroupSupplyChainServiceImpl`, `PricingGroupContractServiceImpl`,
`AccountManagementContractServiceImpl`).

---

`AppBaseServiceImpl.isApp` now serves the app active flag from an in-memory cache
(`appActiveCache`, built with `CacheBuilder`, isolated per tenant when multi tenancy is
enabled) instead of loading the app record. The cache is cleared after commit by the new
`com.axelor.apps.base.db.repo.AppListener` entity listener, declared on `App` in
`axelor-base`.

Two consequences on the semantics of the check:

- The flag is read without flushing the persistence context, so an app installed or
  uninstalled in the current transaction is only seen by `isApp` once that transaction is
  committed. Code that installs an app and then relies on `isApp` in the same transaction
  must commit first.
- Only the `AppBaseService` / `ScriptAppService` path is cached. `AppService.isApp`
  (`axelor-studio`) still loads the app record, so a project overriding `AppService.isApp` no
  longer changes the result of the AOS app checks. Override
  `AppBaseServiceImpl.isApp` instead.

The app checks of the following classes now go through `AppBaseService` instead of
`AppService`. Their constructor signature changes, which breaks subclasses calling it:

- `com.axelor.apps.account.db.repo.PartnerAccountRepository`
- `com.axelor.apps.budget.service.move.MoveReverseServiceBudgetImpl`
- `com.axelor.apps.portal.service.ClientViewServiceImpl`
- `com.axelor.apps.hr.db.repo.PartnerHRRepository`
- `com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl`
- `com.axelor.apps.supplychain.service.saleorder.SaleOrderCopySupplychainServiceImpl`

Among them, the following also rename their injected field from `appService` to
`appBaseService`, which breaks subclasses using it:

- `com.axelor.apps.account.db.repo.PartnerAccountRepository`
- `com.axelor.apps.portal.service.ClientViewServiceImpl`
- `com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl`
- `com.axelor.apps.supplychain.service.saleorder.SaleOrderCopySupplychainServiceImpl`

---

The CRM override of the duplicate merge has been replaced by an event.

`DuplicateObjectsService#removeDuplicate` now fires the `com.axelor.apps.base.service.event.DuplicateObjectsBeforeRemove` event
(original object, duplicate objects, model name) before relations are reassigned and duplicates are removed.
Observers run synchronously, in the same transaction.

`DuplicateObjectsCrmService` has been removed and is replaced by `com.axelor.apps.crm.service.observer.DuplicateObjectsCrmObserver` (priority 10).
Modules that extended `DuplicateObjectsCrmService` must now observe `DuplicateObjectsBeforeRemove` instead of overriding the service.

---

- Init data address templates updated (only on new databases): `townName` required, `city` optional with title "City/Town". To fill the town name of existing addresses:
  `UPDATE base_address a SET town_name = c.name FROM base_city c WHERE a.city = c.id AND (a.town_name IS NULL OR a.town_name = '');`

---

- `Company.legalInformation` is now a large text field: `ALTER TABLE base_company ALTER COLUMN legal_information TYPE text;`

---

- New entity `PartnerContactLink` (table `base_partner_contact_link`) and new field `Partner.partnerContactLinkList` (mappedBy `contact`).
- Saving a contact now aligns the companies' contact lists with its active links: existing contacts must get their links, otherwise they are removed from the contact list of companies other than their main company on next save:
  ```sql
  INSERT INTO base_partner_contact_link (id, version, partner, contact, is_main_company, is_active, email_address, fixed_phone, job_title_function, function_business_card)
  SELECT nextval('base_partner_contact_link_seq'), 0, l.company, c.id, l.company = c.main_partner, true,
    CASE WHEN l.company = c.main_partner THEN c.email_address END, CASE WHEN l.company = c.main_partner THEN c.fixed_phone END,
    CASE WHEN l.company = c.main_partner THEN c.job_title_function END, CASE WHEN l.company = c.main_partner THEN c.function_business_card END
  FROM (SELECT base_partner AS company, contact_partner_set AS contact FROM base_partner_contact_partner_set
        UNION SELECT main_partner, id FROM base_partner WHERE is_contact AND main_partner IS NOT NULL) l
  JOIN base_partner c ON c.id = l.contact;
  ```
- Contact save now rejects a contact whose full name exactly matches another contact.
- New service `PartnerContactLinkService` / `PartnerContactLinkServiceImpl`.
- Constructors changed (new `PartnerContactLinkService` param): `PartnerServiceImpl`, `PartnerSaleServiceImpl`, `PartnerSupplychainServiceImpl`, `PartnerConvertServiceImpl`, `PartnerConvertHRServiceImpl`, `PartnerCreationServiceImpl`, `PartnerCreationServiceSupplychainImpl`.
- `PartnerConvertService.convertToIndividualPartner` now throws `AxelorException`.
- `partner-contact-form`: `mainPartner` is now read-only; action `action-partner-method-add-contact-partner` removed from its `onSave`; `mainPartner` no longer set by `action-partner-contact-record-default` / `action-partner-attrs-partner-seq-editable`.

---

- Removed field `batchList` from `AccountingBatch`, `InvoiceBatch`, `BaseBatch`, `ImportBatch`, `MailBatch`, `ContractBatch`, `CrmBatch`, `HrBatch`, `InterventionBatch`, `ProductionBatch`, `ProjectBatch`, `SaleBatch`, `StockBatch`, `SupplychainBatch` (mappedBy, no DB change): query `Batch` by its batch config instead.
- Removed classes: `AccountingBatchAccountRepository`, `InvoiceBatchAccountRepository`, `BaseBatchBaseRepository`, `MailBatchBaseRepository`, `ContractBatchContractRepository`, `CrmBatchCrmRepository`, `HrBatchHRRepository`, `ProductionBatchManagementRepository`, `SaleBatchSaleRepository`, `SupplychainBatchSupplychainRepository`.

---

- `PartnerApiFetchService.fetch(String)` -> `fetch(String identifier, boolean isSirenSearch)`.
- `PartnerGenerateService.configurePartner(Partner, String, Map)` -> `configurePartner(Partner, String identifier, boolean isSirenSearch, Map)`.
- `GenericApiFetchService`: `fetch`, `getUrl`, `treatResponse`, `getData`, `getApiSireneData` take an extra `boolean isSirenSearch` parameter.
- Action `action-api-sirene-configuration-record-set-parent-siret` renamed to `action-api-sirene-configuration-record-set-parent-siret-siren-numbers`.
- New selection `partner.sirene.api.search.type.select`.

---

- Removed menus `admin-root-organisation` (base), `account-root-bank-order-lcr` (bank-payment) and `purchase-report-maps` (purchase).
- `admin-root-organisation-territory` now has parent `admin-root`, `account-root-bank-order-lcr-bank-orders` now has parent `account-root-bank-orders`, `purchase-maps-partner-suppliers` now has parent `sc-root-purchase-report`.

#### Account

The supplychain and contract overrides of `afterVentilation` have been replaced by an event.

`WorkflowVentilationServiceImpl#afterVentilation` now fires the `com.axelor.apps.account.service.event.InvoiceAfterVentilation` event
at the end of its processing. Observers run synchronously, in the same transaction; an `AxelorException` thrown by an observer
is propagated as is and rolls back the ventilation.
The constructor of `WorkflowVentilationServiceImpl` takes a new `Event<InvoiceAfterVentilation>` parameter.

- `WorkflowVentilationServiceSupplychainImpl` has been removed. Its processing has been moved to the new
  `InvoiceVentilationSupplychainService` / `InvoiceVentilationSupplychainServiceImpl`, called by
  `InvoiceVentilationSupplychainObserver` (priority 10). The helper methods (`saleOrderProcess`, `purchaseOrderProcess`,
  `stockMoveProcess`...) are kept with the same signatures in `InvoiceVentilationSupplychainServiceImpl`.
- `WorkflowVentilationContractServiceImpl` has been removed and is replaced by `InvoiceVentilationContractObserver` (priority 20).

Modules that extended `WorkflowVentilationServiceSupplychainImpl` or `WorkflowVentilationContractServiceImpl` to override
`afterVentilation` must now observe `InvoiceAfterVentilation` instead.

---

Added `AccountConfig.excessPaymentReconcileNumberLimit` (integer, default 50). When set,
`PaymentServiceImpl.useExcessPaymentOnMoveLines` stops after that many reconciliations and
records a message traceback. `PaymentServiceImpl` constructor gained an `AccountConfigService`
parameter.

```sql
UPDATE account_account_config SET excess_payment_reconcile_number_limit = 50 WHERE excess_payment_reconcile_number_limit IS NULL;
```

---

- Removed menu `account-root-accounting-custom-accounting-reports` and action-view `account.root.accounting.custom.accounting.reports`; the `_isCustom` context is no longer used by `accounting-report-form`.
- `AccountingReport.company` is now hidden and synchronized from `companySet` (set when exactly one company is selected).
- `AccountingReportService.resolveReportTypeForCompany(AccountingReport, boolean)` -> `resolveReportTypeForCompany(AccountingReport)`.
- `AccountingReportToolService.getAccountingReportTypeIds(AccountingReport, boolean)` -> `getAccountingReportTypeIds(AccountingReport)`.

---

- New interface methods: `DepositSlipService.removePaymentVoucher(DepositSlip, PaymentVoucher)`, `DepositSlipService.computeTotals(DepositSlip)`, `MoveReverseService.checkBeforeReverse(Move)`, `PaymentVoucherCancelService.checkDepositSlip(PaymentVoucher)`.
- `InvoicePaymentAlertService.validateBeforeReverse(InvoicePayment)` now throws `AxelorException`.
- Constructors: `PaymentVoucherCancelServiceImpl` (new, `DepositSlipService`), `PaymentVoucherCancelServiceBankPayImpl` (added `DepositSlipService`), `InvoicePaymentAlertServiceImpl` and `InvoicePaymentAlertServiceBankPayImpl` (new, `MoveReverseService`).
- Action `action-deposit-slip-record-total-amount-cheque-count` removed, replaced by `action-deposit-slip-method-compute-totals`.

---

- Options 1000, 1001, 1010 and 1011 removed from selection `accounting.report.type.select` (kept in `accounting.report.type.select.export`).
- New views `accounting-report-export-type-grid` and `accounting-report-export-type-form`, used by action `account.conf.reporting.accounting.report.types.export`.
- `AccountingReportType` imports now check `typeSelect` with `com.axelor.csv.script.ImportAccountingReportType.checkTypeSelect(reportExportTypeSelect, typeSelect)`.

---

- New fields: `AccountConfig.originalInvoiceRequiredOnSupplierInvoice`, `Invoice.isPrintedPDFDigitallySigned`.
- Existing account configs keep the requirement disabled; to apply the default (required):
  `UPDATE account_account_config SET original_invoice_required_on_supplier_invoice = true;`
- New service `InvoiceSupplierDocumentService` / `InvoiceSupplierDocumentServiceImpl`, called from `InvoiceManagementRepository.save`.

---

- `MoveLineService.reconcileMoveLinesWithCacheManagement` and `PaymentService.useExcessPaymentOnMoveLinesDontThrow` now return `List<String>` (error messages) instead of `int`; same for protected `PaymentServiceImpl.useExcessPaymentOnMoveLines`.

---

- `InvoiceMergingController.convertSelectedLinesToMergeLines` removed; new `openCustInvoiceMergeWizard` / `openSupplInvoiceMergeWizard`.
- `InvoiceMergingServiceImpl.checkErrors(StringJoiner, InvoiceMergingResult)` -> `checkErrors(StringJoiner, List<Invoice>, InvoiceMergingResult)`.
- New interface method `InvoiceMergingViewService.buildMergeWizardView`.
- Removed actions `action-invoice-method-convert-selected-lines-to-merge-lines`, `action-invoice-mergecustinvoices`, `action-invoice-mergesupplinvoices`; replaced by `action-invoice-method-open-cust-invoice-merge-wizard` / `action-invoice-method-open-suppl-invoice-merge-wizard`.

---

- New method `AnalyticMoveLineQueryService.reverseAll(AnalyticMoveLineQuery)` returning the new record `AnalyticMoveLineQueryService.AnalyticMoveLineReverseResult`.
- `AnalyticMoveLineQueryServiceImpl.getAnalyticMoveLineQuery` now returns a filter with `EXISTS` sub-queries on `self.moveLine` instead of a fixed list of move line ids.
- New protected method `AnalyticMoveLineQueryController.setReverseResponse`.

---

- New service `MoveLineSummaryService` (`MoveLineSummaryServiceImpl`) used by `MoveLineController.fetchSummary`.

---

- Toolbar button `viewMoveBtn` removed from `move-line-form`, replaced by the button `showMoveButton` in its `movePanel` side panel.

---

- New field `PaymentMode.valueForCollectionGroupingSelect` (selection `payment.mode.value.for.collection.grouping.select`), required on value for collection payment modes:
  ```sql
  UPDATE account_payment_mode SET value_for_collection_grouping_select = 1 WHERE value_for_collection_grouping_select IS NULL OR value_for_collection_grouping_select = 0;
  ```
- New method `PaymentVoucherConfirmService.valueForCollectionMoveToGeneratedMove(List<PaymentVoucher>, LocalDate)`, now called by `DepositSlipServiceImpl` instead of the per-voucher method.

---

- Constructor of `AnalyticAttrsServiceImpl` takes the new parameters `AccountService` and `AccountManagementAccountService`.
- New interface method `AnalyticAttrsService.getAnalyticDistributionTemplateDomainFromProduct`.
- Removed action `action-contract-line-attrs-set-analytic-distribution-template-domain`, replaced by `action-contract-line-method-set-domain-analytic-distribution-template`.

#### Bank Payment

The 25 remaining overrides of `axelor-account` classes now guard their bank payment specific
behaviour on `isApp("bank-payment")` and delegate to `super` when the app is off. These
overrides included classes of the accounting core: `MoveCreateServiceImpl`,
`MoveReverseServiceImpl`, `InvoiceTermServiceImpl`, `PaymentSessionValidateServiceImpl`,
`PaymentSessionBillOfExchangeValidateServiceImpl`, the credit transfer batches and the
`InvoicePaymentController`, so a company doing accounting without the Bank Payment app was
still running bank payment code.

The check is done with the app service already injected in the class when there is one
(`AppBankPaymentService`, `AppAccountService`, `AppBaseService`), otherwise `AppBaseService`
comes in through the existing constructor. The classes with no constructor read it with
`Beans.get(AppBaseService.class)`.

`PaymentScheduleLineBankPaymentServiceImpl` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`PaymentScheduleLineServiceImpl` (axelor-account) but overrides none of its methods, it only
adds the rejection methods of `PaymentScheduleLineBankPaymentService`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.bankpayment.service.invoice.payment.InvoicePaymentValidateServiceBankPayImpl`
- `com.axelor.apps.bankpayment.service.InvoiceTermFilterBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.moveline.MoveLineGroupBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.move.MoveGroupOnChangeServiceBankPaymentImpl`
- `com.axelor.apps.bankpayment.service.moveline.MoveLineMassEntryRecordBankPaymentServiceImpl`
- `com.axelor.apps.bankpayment.service.move.MoveReverseServiceBankPaymentImpl`
- `com.axelor.apps.bankpayment.service.PaymentSessionBillOfExchangeValidateBankPaymentServiceImpl`

`MoveReverseServiceBankPaymentImpl` now holds the `appBaseService` field, so
`com.axelor.apps.hr.service.expense.ExpenseMoveReverseServiceImpl` no longer declares its own
and passes the service to `super` instead.

---

Added `InvoiceTermPaymentService` as parameter for `PaymentVoucherConfirmServiceBankPayImpl`'s constructor.

---

- New fields `MoveLine.moveLineBankReconcileNbr` and `MoveLine.bankReconcileNbr` (stored, shown instead of `postedNbr` in the bank reconciliation move line grids). To fill it for existing lines:
  `UPDATE account_move_line SET bank_reconcile_nbr = posted_nbr WHERE posted_nbr IS NOT NULL AND bank_reconcile_nbr IS NULL;`
- New transient field `BankReconciliation.showAlreadyBankReconciledOnPeriodMoveLines`.
- `BankReconciliationReconciliationServiceImpl` constructor: added `SequenceService`, `BankReconciliationRepository`, `MoveLinePostedNbrService`.
- New interface methods: `BankReconciliationQueryService.getRequestMoveLines(boolean)`, `BankReconciliationReconciliationService.unreconcileMoveLines(List<MoveLine>)`, `MoveLinePostedNbrService.updateBankReconcileNbr(MoveLine)`.
- Removed button `showReconciledMoveLineBtn` and action `action-bank-reconciliation-view-show-reconciled-move-lines` from `bank-reconciliation-form`.

---

- New field `PaymentVoucher.bankOrder`; new bank order functional origin 60 (payment voucher).
- `PaymentVoucherCancelService.cancelPaymentVoucher(PaymentVoucher)` now throws `AxelorException`.
- `PaymentVoucherConfirmService` now bound to `PaymentVoucherConfirmServiceBankPayImpl` and `PaymentVoucherCancelServiceImpl` to `PaymentVoucherCancelServiceBankPayImpl` in bank-payment.

---

- In `bank-reconciliation-form`, the labels `alreadyPointedLabel`, `notPointedLabel`, `balanceLabel`, `selectedLabel` and `newBankBalanceLabel` are replaced by the buttons `alreadyPointedBtn`, `notPointedBtn`, `balanceBtn`, `selectedBtn` and `newBankBalanceBtn`.

---

- New fields `InvoiceTerm.lcrAccounted` and `InvoiceTerm.batchSet`.
- New option `4` (Customer invoice terms) in the bill of exchange data type selection of `AccountingBatch` (`AccountingBatchRepository.BILL_OF_EXCHANGE_DATA_CUSTOMER_INVOICE_TERM`).
- New interface `InvoicePaymentCreateServiceBankPay`, now implemented by `InvoicePaymentCreateServiceBankPayImpl`.
- New service `BillOfExchangeInvoiceTermQueryService` and batch classes `BatchBillOfExchangeInvoiceTerm`, `BatchBillOfExchangeSendBillingInvoiceTerm`, `BatchBankOrderGenerationBillOfExchangeInvoiceTerm`.

---

- New field `BankReconciliationLine.reconcileNumber`.
- New sequence type `bankReconciliation` (`SequenceRepository.BANK_RECONCILIATION`): only created for new databases, a "Bank reconciliation" sequence must be created for each company of an existing database.
- Constructor of `BankReconciliationValidateService` takes the new parameters `BankReconciliationSelectedLineComputationService` and `SequenceService`.
- Constructor of `BankReconciliationSelectedLineComputationServiceImpl` takes the new parameter `BankReconciliationLineRepository`.
- New interface methods `BankReconciliationLineService.checkReconcileToMoveLine`, `reconcileBRLToMoveLine`, and `BankReconciliationSelectedLineComputationService.getMoveLineRemainingAmount`, `computeSelectedBankReconciliationLinesTotal`, `computeBankReconciliationLinesTotal`.

#### Human Resource

The 14 remaining cross-module overrides of `axelor-human-resource` now guard their HR specific
behaviour on `isApp(...)` and delegate to `super` when the app is off. The module declares
four apps (`employee`, `expense`, `timesheet`, `leave`) where `expense`, `timesheet` and
`leave` all depend on `employee`, so the guard uses the app that owns the added behaviour:

- `isApp("expense")` for the overrides of `axelor-account` and `axelor-bank-payment` that
  branch on `Move.expense` / `Expense`: `BatchCreditTransferExpensePaymentHR`,
  `BankOrderLineOriginServiceHRImpl`, `MoveValidateHRServiceImpl`, `MoveLineTaxHRServiceImpl`,
  `ReconcileCheckServiceHRImpl`, `AnalyticMoveLineGenerateRealServiceHrImpl`.
- `isApp("employee")` for the overrides driven by the employee link: `UserHRRepository`,
  `PartnerHRRepository`, `PartnerConvertHRServiceImpl`, and the three overrides of
  `axelor-project` (`ProjectDashboardHRServiceImpl`, `ProjectActivityDashboardServiceHRImpl`,
  `TaskTemplateHrServiceImpl`), consistent with `ProjectHRRepository` and
  `ProjectTaskHRRepository` which already guard on that app.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, own or inherited), otherwise it comes in through the existing constructor.
The classes with no constructor read it with `Beans.get(AppBaseService.class)`.

`AccountConfigHRService` and `PublicHolidayHrServiceImpl` needed no guard and are listed in
`config/app-override-guard-allowlist.txt` as justified exceptions: both are bound in place of
a class of a lower module but override none of its methods. `AccountConfigHRService` only adds
the expense account getters, and `PublicHolidayHrServiceImpl.checkPublicHolidayDay(LocalDate,
Employee)` is an overload declared by `PublicHolidayHrService`, not an override of
`PublicHolidayServiceImpl.checkPublicHolidayDay(LocalDate, EventsPlanning)`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.hr.service.PartnerConvertHRServiceImpl`
- `com.axelor.apps.hr.service.bankorder.BankOrderLineOriginServiceHRImpl`
- `com.axelor.apps.hr.service.ReconcileCheckServiceHRImpl`

---

- New interface method `ProjectPlanningTimeService.getPlannedHrsByTask(Project)`.

---

- New interface method `ExpenseAnalyticService.refreshAnalyticDistribution(ExpenseLine)`.

---

- New service `LeaveRequestDraftService.draft(LeaveRequest)`, new endpoint `PUT /leave-request/draft/{leaveRequestId}`.
- Action `action-leave-request-record-draft` removed, replaced by `action-leave-request-group-draft`.

---

- New interface methods `ExpenseAnalyticService.computeAnalyticDistributionTemplate(ExpenseLine)` and `applyAnalyticDistribution(ExpenseLine)`.
- `ExpenseLineCreateServiceImpl` constructor: `AppAccountService` removed.
- `ExpenseLineToolServiceImpl` and `ExpenseLineUpdateServiceImpl` constructors: new `ExpenseAnalyticService` parameter.

---

- `employee-form`: panels `contactPanel`, `hrPanel`, `contactInformationPanel`, `medicalVisitDatePanel`, `editContactPanel`, `booleanPanel` and the read-only `imagePanel` removed; new `generalInfoPanel`, `photoPanel`, `identityPanel`, `contactInfoPanel`, `hrInfoPanel`, `personalInfoEditPanel`, `contactsPanel`. Field `webSite` no longer shown in the form.

#### Mobile Settings

- New field `AppMobileSettings.isTeamAppEnabled`.
- New `MobileConfig` sequence `app-team` (selection `mobilesettings.mobile.config.sequence.select`), created by init-data only; existing databases need the record:
  `INSERT INTO mobilesettings_mobile_config (id, version, import_id, sequence, is_app_enabled, is_customize_menu_enabled) VALUES (nextval('mobilesettings_mobile_config_seq'), 0, '13', 'app-team', false, false);`

#### Purchase

- New entity `PurchaseBatch` and field `Batch.purchaseBatch`; new menu `admin-root-batch-purchase`.
- New field `PurchaseConfig.supplierReminderTemplateSet`: email templates to set per company to send reminders.
- New schedule `SupplierReminderJob` (inactive) imported by data-init.
- New method `TemplateMessageServiceBaseImpl.generateMessage(Model, Template, Map<String, Object>)`.

---

- New field `PurchaseRequestLine.purchaseOrder`.
- `PurchaseRequestService.generatePo(...)` and `PurchaseRequestToPoCreateService.createFromRequests(...)`: added a `Partner defaultSupplier` parameter.
- New interface methods: `PurchaseRequestWorkflowService.purchasePurchaseRequestsByPo`, `unlinkPurchaseRequestsFromPo`, `generatePurchaseOrderFromRequest`; `PurchaseOrderLineService.fillPrice(PurchaseOrderLine, PurchaseOrder)`.
- Constructors: `PurchaseOrderWorkflowServiceImpl`, `PurchaseOrderWorkflowServiceSupplychainImpl`, `PurchaseOrderWorkflowBudgetServiceImpl` (added `PurchaseRequestWorkflowService`); `PurchaseRequestWorkflowServiceImpl` (added `PurchaseRequestRepository`).
- `PurchaseRequestToPoCreateServiceImpl`: `createPurchaseOrder(PurchaseRequest, Company)` -> `createPurchaseOrder(PurchaseRequest, Partner, Company)`, `getGroupBySupplierKey(PurchaseRequest)` -> `getGroupBySupplierKey(PurchaseRequest, Partner)`, `generatePoLinesPurchaseRequest` lost its `boolean` parameter, `findLineByProductAndUnit` removed.
- Action `action-purchase-request-set-group-by-supplier` removed (replaced by `action-purchase-request-attrs-supplier`).

#### Sale

- New fields `SaleOrderLine.customerCatalog` (+ transient `customerProductCode`), `InvoiceLine.customerCatalog`, `StockMoveLine.customerCatalog`.
- Sale order, invoice and stock move printings now read the customer reference from these fields; to keep it on existing documents:
  `UPDATE sale_sale_order_line sol SET customer_catalog = (SELECT cc.id FROM sale_customer_catalog cc JOIN sale_sale_order so ON so.id = sol.sale_order WHERE cc.product = sol.product AND cc.customer_partner = so.client_partner ORDER BY cc.id LIMIT 1) WHERE sol.customer_catalog IS NULL;`
  `UPDATE stock_stock_move_line sml SET customer_catalog = sol.customer_catalog FROM sale_sale_order_line sol WHERE sml.sale_order_line = sol.id AND sml.customer_catalog IS NULL;`
  `UPDATE account_invoice_line il SET customer_catalog = sol.customer_catalog FROM sale_sale_order_line sol WHERE il.sale_order_line = sol.id AND il.customer_catalog IS NULL;`
- New service `SaleOrderLineCustomerCatalogService`.
- `SaleOrderOnChangeServiceImpl` and `SaleOrderOnChangeSupplychainServiceImpl` constructors: added `SaleOrderLineCustomerCatalogService`.
- The supplychain `invoice-line-form` is now a real extension (id `supplychain-invoice-line-form`).

---

- New field `AppBase.enableEcoTax`: eco-tax fields on products, sale order lines and invoice lines are now only displayed when it is enabled; set it to true to keep the previous behaviour.
- `Product.defaultEcoTaxAmount` and `Product.defaultEcoTaxMention` moved from axelor-account to axelor-base (same table `base_product`, no SQL needed).
- New fields `SaleOrderLine.ecoTaxAmount` and `SaleOrderLine.ecoTaxMention`.
- Removed view extension `account-product-form` (axelor-account `Product.xml` deleted).
- New interface method `SaleOrderLineProductService.fillEcoTaxInformation(SaleOrderLine)`.

#### Supply Chain

The `orderBloquedMessage` field has been moved from `Company` (owned by `axelor-sale`) to
`SaleConfig` (now owned by `axelor-supplychain`) and renamed to `orderBlockedMessage`. It is
no longer displayed on the company form and is now available on the sale configuration form,
in the customer credit panel.

`AccountingSituationSupplychainServiceImpl.checkExceededUsedCredit` now reads the message
from `company.getSaleConfig().getOrderBlockedMessage()` instead of
`company.getOrderBloquedMessage()`.

This is a destructive database change: the `base_company.order_bloqued_message` column is
dropped and its data is moved to `sale_sale_config.order_blocked_message`. Run the following
migration before dropping the column, and validate it against your data before applying to
production:

```sql
ALTER TABLE sale_sale_config ADD COLUMN IF NOT EXISTS order_blocked_message text;

UPDATE sale_sale_config sc
SET order_blocked_message = c.order_bloqued_message
FROM base_company c
WHERE c.id = sc.company
  AND c.order_bloqued_message IS NOT NULL;

ALTER TABLE base_company DROP COLUMN IF EXISTS order_bloqued_message;
```

---

The 53 remaining cross-module overrides of `axelor-supplychain` now guard their
supplychain specific behaviour on `isApp("supplychain")` and delegate to `super` when the
app is off. The check is done with the app service already injected in the class when
there is one (`AppSupplychainService`, `AppBaseService`, `AppAccountService`,
`AppSaleService`, `AppPurchaseService`), otherwise `AppBaseService` is injected.

Five classes needed no guard and are now listed in
`config/app-override-guard-allowlist.txt` as justified exceptions: they are bound in place
of a class of a lower module but override none of its methods, they only add the methods of
their own supplychain interface (`AdvancePaymentServiceSupplychainImpl`,
`StockLocationUtilsServiceSupplychainImpl`, `AccountingCutOffSupplyChainServiceImpl`,
`PartnerSupplychainServiceImpl`, `PartnerLinkSupplychainServiceImpl`).

The following classes get a new constructor parameter, which breaks subclasses calling
their constructor:

- `com.axelor.apps.supplychain.service.workflow.WorkflowCancelServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.StockHistoryServiceSupplyChainImpl`
- `com.axelor.apps.supplychain.service.invoice.InvoiceMergingServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.batch.SaleBatchSupplyChainService`
- `com.axelor.apps.supplychain.service.cartline.CartLineProductSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.cart.CartResetSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.ConfiguratorCheckServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.TrackingNumberCompanySupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.pricing.PricingGroupSupplyChainServiceImpl`
- `com.axelor.apps.supplychain.service.analytic.AnalyticMoveLineParentSupplychainServiceImpl`
- `com.axelor.apps.supplychain.service.PurchaseOrderLineTaxComputeSupplychainServiceImp`
- `com.axelor.apps.supplychain.db.repo.SaleOrderSupplychainRepository`
- `com.axelor.apps.supplychain.db.repo.LogisticalFormSupplychainRepository`

These ones had no constructor and now have one, which breaks subclasses too:

- `com.axelor.apps.supplychain.service.purchaseorderline.view.PurchaseOrderLineViewServiceSupplychainImpl`
- `com.axelor.apps.supplychain.rest.StockProductRestServiceSupplychainImpl`
- `com.axelor.apps.supplychain.service.StockMoveCurrencyServiceSupplychainImpl`

`SaleOrderSupplychainRepository` and `LogisticalFormSupplychainRepository` take the service
through their existing constructor, which breaks their subclasses too. The four
repositories that have no constructor read the check through
`Beans.get(AppBaseService.class)`, the way they already fetch their other collaborators, so
they gain neither a field nor a constructor.

---

- New entity `SupplierDispute` (+ `SupplierDispute.contract` in contract, `SupplierDispute.qualityImprovement` in quality).
- New fields `Partner.supplierDisputeAvgResolutionDays`, `Partner.supplierDisputeFavourableRate`, `Partner.supplierClosedDisputeCount`, same on `SupplierScoreHistory`.
- New fields `PurchaseConfig.supplierDisputeOpeningMessageTemplate` and `PurchaseConfig.supplierDisputeAwaitingResponseMessageTemplate`.
- New sequence type `supplierDispute`: create a sequence per company on existing databases.
- `SupplierScoreServiceImpl` and `SupplierScoreQualityServiceImpl` constructors: added `SupplierDisputeIndicatorService`.

---

- New entity `PurchaseOrderAcknowledgment` and field `PurchaseOrderLine.purchaseOrderAcknowledgmentList`.
- `ForecastRecapServiceImpl` constructor: added `PurchaseOrderAcknowledgmentService`.

---

- New entity `SupplierScoreHistory` (table `supplychain_supplier_score_history`).
- New fields: `Partner.supplierScore`, `Partner.supplierOtdRate`, `Partner.supplierConformityRate`, `Partner.supplierAssessedReceptionCount`, `Partner.supplierScoreComputedOn`, `Partner.supplierScoreHistoryList`, `Partner.supplierOpenQiRate` (quality), `SupplychainBatch.supplierPartnerSet`.
- New app fields: `AppSupplychain.manageSupplierScore`, `supplierScoreRollingMonths`, `supplierScoreOtdWeight`, `supplierScoreConformityWeight`, `autoComputeSupplierOtdRate`, `autoComputeSupplierConformityRate`, and (quality) `supplierScoreQiWeight`, `autoComputeSupplierOpenQiRate`. Existing app rows get no value for the defaulted ones:
  `UPDATE studio_app_supplychain SET supplier_score_rolling_months = 12, supplier_score_otd_weight = 1, supplier_score_conformity_weight = 1, supplier_score_qi_weight = 1, auto_compute_supplier_otd_rate = true, auto_compute_supplier_conformity_rate = true, auto_compute_supplier_open_qi_rate = true;`
- Constructors changed (+ `SupplierScoreService`): `StockMoveServiceSupplychainImpl` and its subclasses, `QualityImprovementManagementRepository`.

---

- New interface methods `InvoiceServiceSupplychain.getSaleOrderIds(Invoice)` and `getPurchaseOrderIds(Invoice)`.

---

- `SaleOrderInvoiceServiceImpl`, `SaleOrderInvoiceContractServiceImpl`, `SaleOrderBudgetServiceImpl` constructors: new `TimetableRepository` parameter.

---

- New field `Timetable.invoicedAmount`. Existing invoiced timetables:
  `UPDATE supplychain_timetable SET invoiced_amount = amount WHERE invoiced = true;`
- `TimetableService.deleteInvoiceTimeTable(Invoice)` renamed to `cancelTimetable(Invoice)`; new interface method `updateTimetables(Invoice)`.
- `TimetableServiceImpl` constructor: new `PurchaseOrderInvoiceService` parameter.
- `InvoiceServiceSupplychainImpl` constructor: new `TimetableService` parameter.
- `WorkflowCancelServiceSupplychainImpl` and `WorkflowCancelServiceContractImpl` constructors: new `TimetableService` parameter.

#### Stock

Added the `supplierDeliveryDate` date field to `StockMove`.

```sql
ALTER TABLE stock_stock_move ADD COLUMN supplier_delivery_date date;
```

#### Production

The 29 remaining cross-module overrides of `axelor-production` now guard their production
specific behaviour on `isApp("production")` and delegate to `super` when the app is off.
Among them the five overrides of `axelor-quality` services, which were applying production
behaviour (manufacturing order, operation order, production process line) to the quality
module on a base where Production is not installed.

The check is done with the app service already injected in the class when there is one
(`AppProductionService`, `AppBaseService`, `AppSaleService`, `AppPurchaseService`,
`AppSupplychainService`), otherwise `AppBaseService` comes in through the existing
constructor. The five repositories, which have no constructor, read it with
`Beans.get(AppBaseService.class)` the way they already fetch their other collaborators.

`StockConfigProductionService` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`StockConfigService` (axelor-stock) but overrides none of its methods, it only adds the
production stock location getters.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.production.service.SaleOrderLineOnSaleSupplyChangeServiceProductionImpl`
- `com.axelor.apps.production.service.TrackingNumberCompanyProductionServiceImpl`
- `com.axelor.apps.production.service.configurator.ConfiguratorCheckServiceProductionImpl`
- `com.axelor.apps.production.service.SaleOrderLineComputeQtyProductionServiceImpl`
- `com.axelor.apps.production.service.QualityImprovementUpdateProductionServiceImpl`
- `com.axelor.apps.production.rest.QualityImprovementParseProductionServiceImpl`
- `com.axelor.apps.production.service.ControlEntryProductionServiceImpl`

---

A new `ConsumedStockMoveLineValuationService` values consumed stock move lines at the WAP
price recorded when they were realized, or at their company unit price if none was recorded.
It is used by both the real cost sheet and the manufacturing order material cost.

The constructors of the following classes have a new `ConsumedStockMoveLineValuationService`
parameter:
- `CostSheetServiceImpl`
- `ManufOrderCostServiceImpl`

---

- New service `ManufOrderCostService`.

---

Final control check, quarantine and automatic quality improvements on non-compliant receptions:

- New fields: `QualityConfig.manufOrderFinalControlCheckSelect`, `QualityConfig.manufOrderConformityDeclarationPrintTemplate`, `QualityConfig.quarantineStockLocation`, `QualityConfig.receptionQiDetection`, `StockLocation.quarantineStockLocation`, `AppQuality.redirectNonCompliantReceptionToQuarantine`, `AppQuality.createQiOnNonCompliantReception`, `QualityImprovement.isAutomaticallyCreated`.
- `StockMoveServiceProductionImpl` now extends `StockMoveServiceQualityImpl` (was `StockMoveServiceSupplychainImpl`); new constructor params `AppQualityService`, `NonCompliantReceptionService`, `ReceptionQualityImprovementCancelService`.
- Constructors changed: `ManufOrderWorkflowServiceImpl` and `ManufOrderWorkflowMaintenanceServiceImpl` (+ `ManufOrderFinalControlCheckService`), `ControlEntryServiceImpl` and `ControlEntryProductionServiceImpl` (+ `StockMoveLineRepository`).
- New interface methods: `ControlEntryService.finish`, `ControlEntryService.getSamplesResult`, `QualityImprovementCreateService.createQualityImprovementFromStockMoveLine`, `QualityImprovementPrefillService.getDefaultDetection(StockMoveLine)`, `QualityImprovementService.getCancelledQIStatus`.

---

- New service `ManufOrderMultiLevelPlanningService`: `generateAllSubManufOrder`, `getToConsumeSubBomList`, `planSelectedOrdersAndDiscardOthers` and `getChildrenManufOrder` moved there from `ManufOrderService`/`ManufOrderServiceImpl` (with protected helpers `generateChildMOs`, `createDraftManufOrder`, `setParentMo`, `getDefaultBOMCached`, `getManualSequence`).
- `ManufOrderServiceImpl` constructor: `PartnerRepository` removed.
- `ManufOrderQueryServiceImpl` constructor: `ManufOrderService` replaced by `ManufOrderMultiLevelPlanningService`.
- `ManufOrderProductRestServiceImpl` constructor: new `ManufOrderMultiLevelPlanningService` parameter.
- `ManufOrderController.generateMultiLevelManufOrder` removed.
- Removed view `multi-level-generated-draft-manuf-order-wizard-form` and actions `action-manuf-order-method-generate-multi-level`, `action-manuf-order-attrs-multi-level-wizard-onnew`, `action-manuf-order-view-open-form-view-onclick`; new grid `multi-level-draft-manuf-order-grid` and panel `multiLevelPanel` in `manuf-order-form`.

---

- `app-production-config-form`: panels `productionConfigurationPanel`, `firstConfigurationPanel`, `secondConfigurationPanel` and `actionsPanel` removed; new `mainPanelTab` and `companyConfigurationPanel`.

#### Maintenance

The 9 overrides of `axelor-production` now guard their maintenance specific behaviour on
`isApp("maintenance")` and delegate to `super` when the app is off. Until now none of them
carried a guard, so maintenance behaviour was injected into every manufacturing order, bill of
material, cost sheet and MRP process as soon as the module was deployed.

Most of these overrides already branched on `ManufOrder.typeSelect == TYPE_MAINTENANCE` before
falling back to `super`; the guard now short circuits them one level earlier, so a manufacturing
order of that type left over from a deactivated app no longer takes the maintenance path.

`CostSheetServiceMaintenanceImpl` carries the check in its two `isMaintenance(...)` helpers,
which every one of its eight overrides already goes through.

The check is done with the `appBaseService` already inherited from the overridden production
service when there is one, otherwise it comes in through the existing constructor
(`OperationOrderStockMoveServiceMaintenanceImpl`) or is read with
`Beans.get(AppBaseService.class)` in the two classes that have no constructor
(`BillOfMaterialComputeNameServiceMaintenanceImpl`, `ProductionBatchMaintenanceService`).

`BillOfMaterialServiceMaintenanceImpl` needed no guard and is now listed in
`config/app-override-guard-allowlist.txt` as a justified exception: it is bound on
`BillOfMaterialService` (axelor-production) but overrides none of its methods, `getFileName` and
`getReportLink` being declared by `BillOfMaterialMaintenanceService` only.

`com.axelor.apps.maintenance.service.OperationOrderStockMoveServiceMaintenanceImpl` gets a new
constructor parameter, which breaks subclasses calling it.

#### Quality

`ControlEntryPlanLine.planAttrs` and `ControlEntryPlanLine.entryAttrs` (json custom field
containers) are removed. A field controlled by a control type is defined by the new entity
`ControlTypeField` (`name`, `code`, `typeSelect`, `valueSet`, `isRequired`) and attached to its
control type by the new entity `ControlTypeFieldLine`, which carries the order of the field and
the side it is used on: a reference field through `planControlType`, a measured one through
`entryControlType`. A control type therefore exposes `ControlType.planFieldLineList` and
`ControlType.entryFieldLineList`, and the same field can be reused by several control types with
a different rank in each. Values are stored in the new entity `ControlTypeFieldValue`, reachable
through `ControlEntryPlanLine.planValueList` (reference values of a control plan line) and
`ControlEntryPlanLine.entryValueList` (values measured on a control entry sample line).

Reference values are no longer duplicated on the control entry sample lines: an entry line reads
them through `controlPlanLine.planValueList`, which is what the "Targets" dashlet of the control
entry sample line form displays.

Conformity formulas must be rewritten: `$planAttrs.<field>` becomes `plan.<code>` and
`$entryAttrs.<field>` becomes `entry.<code>`, where `<code>` is `ControlTypeField.code`. A decimal
field yields a `BigDecimal`, a text field a `String`, a boolean field a `Boolean` and a selection
field a `CharacteristicProperty` record.

`ControlEntryPlanLineServiceImpl` and `ControlEntryPlanLineManagementRepository` have new
constructor arguments. `QualityExceptionMessage.EVAL_FORMULA_NULL_FIELDS` is replaced by
`QualityExceptionMessage.EVAL_FORMULA_ERROR` and `CONTROL_TYPE_FIELD_VALUE_REQUIRED`.

The `MetaJsonField` init data of the quality module (`quality_controlEntryPlanLineMetaJsonField.csv`)
is removed and replaced by `quality_controlTypeField.csv`, `quality_controlTypeFieldLine.csv` and
`quality_characteristicProperty.csv`.

Creating the control entry samples writes one row per measured value, that is samples x control
plan lines x measure fields of the control type. Measured on PostgreSQL at about 1.3 ms per
value: under a second for a usual control plan, around 30 s for an extreme one (20 samples x 30
lines x 40 measure fields = 24 000 values). The cost is the per row ORM insert, so enabling
`hibernate.jdbc.batch_size` only saves about 10%.

---

- New fields `Partner.supplierNonConformityRate`, `Partner.supplierQualityScore`, `Partner.supplierQualityTrendSelect`, `SupplierScoreHistory.supplierNonConformityRate`, `SupplierScoreHistory.supplierQualityScore`.
- New app configuration fields on `AppSupplychain`, to set on existing databases:
  `UPDATE studio_app_supplychain SET supplier_score_non_conformity_weight = 0.5, auto_compute_supplier_non_conformity_rate = true, supplier_score_gravity_critical_weight = 10, supplier_score_gravity_major_weight = 3, supplier_score_gravity_minor_weight = 1, supplier_quality_trend_months = 3, supplier_quality_trend_tolerance = 5;`
- New selection `quality.supplier.quality.trend.select`.
- `QualityImprovementManagementRepository.findPersistedSupplierPartnerId` replaced by `findPersistedState`.

---

- New `ControlTypeFieldManagementRepository` bound to `ControlTypeFieldRepository` (checks usage in `remove`).
- New service `ControlTypeFieldService` / `ControlTypeFieldServiceImpl` (`checkControlTypeUsage`).

---

- `QualityImprovementCreateService.createQualityImprovementFromControlEntry` takes a new `int type` parameter.
- Constructors changed: `ControlEntryServiceImpl` and `ControlEntryProductionServiceImpl` (+ `QualityImprovementRepository`), `QualityImprovementCreateServiceImpl` (+ `QualityImprovementPrefillService`, `QIIdentificationService`).
- New interface method `ControlEntryService.getOpenQualityImprovementSequences`; new service `QualityImprovementPrefillService` / `QualityImprovementPrefillServiceImpl` (overridden by `QualityImprovementPrefillProductionServiceImpl` in production).

#### Contract

The 10 remaining cross-module overrides of these three modules now guard their behaviour on
their own app and delegate to `super` when it is off:

- `isApp("contract")` on the eight overrides of `axelor-supplychain` and `axelor-account`
  (`AnalyticMoveLineContractServiceImpl`, `InvoiceLineAnalyticContractServiceImpl`,
  `WorkflowCancelServiceContractImpl`, `PricingGroupContractServiceImpl`,
  `AccountManagementContractServiceImpl`, `SaleOrderInvoiceContractServiceImpl`,
  `PurchaseOrderInvoiceContractServiceImpl`, `AnalyticMoveLineParentContractServiceImpl`);
- `isApp("intervention")` on `ContractInterventionServiceImpl`, which overrides
  `ContractServiceImpl` of axelor-contract;
- `isApp("cash-management")` on `OpportunitySaleOrderCashManagementServiceImpl`.

Two of them were changing accounting behaviour outside their own perimeter:
`AccountManagementContractServiceImpl.getProductAccount` returned no account at all for the
year end bonus product, and the two `mergeInvoice` overrides were writing the contract set on
every merged invoice.

The check is done with the app service already injected in the class when there is one
(`AppBaseService`, `AppAccountService`, `AppSupplychainService`), otherwise `AppBaseService`
comes in through the existing constructor.

Nothing is allowlisted for these three modules: their `KNOWN DEBT` sections disappear from
`config/app-override-guard-allowlist.txt`.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.contract.service.AccountManagementContractServiceImpl`
- `com.axelor.apps.contract.service.WorkflowCancelServiceContractImpl`
- `com.axelor.apps.contract.service.pricing.PricingGroupContractServiceImpl`
- `com.axelor.apps.contract.service.AnalyticMoveLineParentContractServiceImpl`

---

- New fields: `AppContract.isPackManagement`, `ContractLine.isShowTotal`, `ContractLine.isHideUnitAmounts`.
- New repositories `InvoiceContractRepository` (bound to `InvoiceSupplychainRepository`) and `SaleOrderContractRepository` (bound to `SaleOrderSupplychainRepository`); `BudgetInvoiceRepository` and `SaleOrderBudgetRepository` now extend them.
- New services `ContractLinePackService` and `AppContractService`.

#### Budget

`axelor-budget` already had 19 of its 23 cross-module overrides guarded on
`isApp("budget")`. The four that were left now carry the same guard and delegate to `super`
when the app is off:

- `MoveValidateBudgetServiceImpl.accounting` was computing the budget distribution of every
  move before accounting it;
- `MoveLineCreateBudgetServiceImpl.fillMoveLineWithInvoiceLine` was copying the budget fields
  and distributions of the invoice line onto every move line;
- `MoveLineConsolidateBudgetServiceImpl.consolidateMoveLine` was merging the budget
  distributions of consolidated move lines;
- `MoveGroupBudgetServiceImpl.checkBeforeSave` was validating the budget dates of every move
  on save, and could block a save with a budget error on a base without the Budget app.

The check uses the `appBaseService` already inherited from the overridden service where there
is one, and the module's own `AppBudgetService` — the service the other 19 guards use — where
nothing was available.

The following classes get a new constructor parameter, which breaks subclasses calling it:

- `com.axelor.apps.budget.service.move.MoveLineConsolidateBudgetServiceImpl`
- `com.axelor.apps.budget.service.move.MoveGroupBudgetServiceImpl`

The `KNOWN DEBT - axelor-budget` section disappears from
`config/app-override-guard-allowlist.txt`.

---

- New field `Budget.allowBudgetImputationOnChildAccounts`.
- New interface methods `BudgetService.findBudgetByAccountWithKey` and `BudgetService.getAccountDomainWithParents`.

#### Project

- New fields: `ProjectBatch.fetchLimit`, `ProjectBatch.toDoAnticipationDays`, `ProjectBatch.overdueLookbackDays`, `ProjectBatch.overdueReminderFrequencyDays`.
- New interface method `ProjectTaskToolService.isCompleted(ProjectTask)`.
- `BatchRemoveTaskStatusService` now extends the new `com.axelor.apps.project.service.batch.BatchStrategy` (instead of the base one).
- `project-batch-form`: button `removeTaskStatusBtn` renamed `runBatchBtn`.

---

- `ProjectTaskProgressUpdateServiceImpl`: new constructor with `ProjectTaskRepository`; protected `updateChildrenProgress(ProjectTask, BigDecimal, int)` and `updateParentsProgress(ProjectTask, int)` take an extra `Map<Long, List<ProjectTask>>` parameter.

[9.2.5]: https://github.com/axelor/axelor-open-suite/compare/v9.2.4...v9.2.5
[9.2.4]: https://github.com/axelor/axelor-open-suite/compare/v9.2.3...v9.2.4
[9.2.3]: https://github.com/axelor/axelor-open-suite/compare/v9.2.2...v9.2.3
[9.2.2]: https://github.com/axelor/axelor-open-suite/compare/v9.2.1...v9.2.2
[9.2.1]: https://github.com/axelor/axelor-open-suite/compare/v9.2.0...v9.2.1
[9.2.0]: https://github.com/axelor/axelor-open-suite/compare/v9.1.10...v9.2.0
