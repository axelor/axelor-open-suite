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
package com.axelor.apps.sale.service.saleorderline.subline;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import java.util.List;
import java.util.Map;

public interface SaleOrderLineCommercialBomService {

  /**
   * Creates sub sale order lines from the commercial BOM of the product on the given sale order
   * line. Only root-level BOM entries (parentCommercialBom == null) are mapped; their children are
   * mapped recursively as nested sub-lines.
   *
   * @return list of root sub-lines to set on subSaleOrderLineList, or an empty list if the product
   *     has no commercial BOM
   */
  List<SaleOrderLine> createSubLinesFromCommercialBom(
      SaleOrderLine saleOrderLine, SaleOrder saleOrder) throws AxelorException;

  Map<String, Object> computeLineAndSubLinesFromProduct(
      SaleOrder saleOrder, SaleOrderLine saleOrderLine) throws AxelorException;
}
