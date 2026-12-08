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
package com.axelor.apps.base.service.observer;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.service.WorkflowStatusGuardService;
import com.axelor.apps.base.service.exception.TraceBackService;
import com.axelor.db.Model;
import com.axelor.event.Observes;
import com.axelor.events.PreRequest;
import com.axelor.events.RequestEvent;
import com.axelor.inject.Beans;
import com.axelor.rpc.Request;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Named;
import javax.persistence.PersistenceException;
import org.apache.commons.collections.CollectionUtils;

public abstract class WorkflowStatusGuardObserver {

  protected abstract Class<? extends Model> getGuardedModel();

  @SuppressWarnings("unchecked")
  void onSave(@Observes @Named(RequestEvent.SAVE) PreRequest event) {
    Request request = event.getRequest();
    Class<? extends Model> rootModel = (Class<? extends Model>) request.getBeanClass();
    try {
      WorkflowStatusGuardService workflowStatusGuardService =
          Beans.get(WorkflowStatusGuardService.class);
      for (Map<String, Object> values : getSavedValues(request)) {
        workflowStatusGuardService.checkNestedStatusUnchanged(rootModel, values, getGuardedModel());
      }
    } catch (AxelorException e) {
      throw toPersistenceException(e);
    }
  }

  @SuppressWarnings("unchecked")
  void onMassUpdate(@Observes @Named(RequestEvent.MASS_UPDATE) PreRequest event) {
    Request request = event.getRequest();
    List<Object> records = request.getRecords();
    if (!getGuardedModel().equals(request.getBeanClass())
        || CollectionUtils.isEmpty(records)
        || !(records.get(0) instanceof Map)) {
      return;
    }
    try {
      Beans.get(WorkflowStatusGuardService.class)
          .checkMassUpdateStatusUnchanged((Map<String, Object>) records.get(0));
    } catch (AxelorException e) {
      throw toPersistenceException(e);
    }
  }

  @SuppressWarnings("unchecked")
  protected List<Map<String, Object>> getSavedValues(Request request) {
    List<Object> records = request.getRecords();
    if (CollectionUtils.isEmpty(records)) {
      return request.getData() == null ? List.of() : List.of(request.getData());
    }
    return records.stream()
        .filter(Map.class::isInstance)
        .map(record -> (Map<String, Object>) record)
        .collect(Collectors.toList());
  }

  protected PersistenceException toPersistenceException(AxelorException e) {
    TraceBackService.traceExceptionFromSaveMethod(e);
    return new PersistenceException(e.getMessage(), e);
  }
}
