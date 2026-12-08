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
package com.axelor.apps.base.service;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.db.EntityHelper;
import com.axelor.db.JpaRepository;
import com.axelor.db.Model;
import com.axelor.db.mapper.Mapper;
import com.axelor.db.mapper.Property;
import com.axelor.i18n.I18n;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class WorkflowStatusGuardServiceImpl implements WorkflowStatusGuardService {

  protected static final String ID = "id";
  protected static final String VERSION = "version";
  protected static final String STATUS_SELECT = "statusSelect";

  @Override
  public void checkStatusUnchanged(
      JpaRepository<? extends Model> repository, Map<String, Object> values)
      throws AxelorException {
    if (repository == null || values == null || !values.containsKey(STATUS_SELECT)) {
      return;
    }
    Integer requestedStatus = toInteger(values.get(STATUS_SELECT));
    Long id = findId(values);
    if (id == null) {
      return;
    }

    // Same rules as JPA.edit: an existing record sent without its version is not edited, and a
    // stale version is rejected by the optimistic lock.
    Object requestedVersion = values.get(VERSION);
    if (requestedVersion == null) {
      return;
    }
    Model stored = repository.find(id);
    if (stored == null || !Objects.equals(requestedVersion, stored.getVersion())) {
      return;
    }
    Object storedStatus = Mapper.of(EntityHelper.getEntityClass(stored)).get(stored, STATUS_SELECT);
    if (Objects.equals(storedStatus, requestedStatus)) {
      return;
    }
    throw new AxelorException(
        stored,
        TraceBackRepository.CATEGORY_INCONSISTENCY,
        I18n.get(BaseExceptionMessage.WORKFLOW_STATUS_CHANGE_NOT_ALLOWED));
  }

  @Override
  public void checkNestedStatusUnchanged(
      Class<? extends Model> rootModel,
      Map<String, Object> values,
      Class<? extends Model> guardedModel)
      throws AxelorException {
    if (rootModel == null || values == null || guardedModel == null) {
      return;
    }
    checkNestedValues(rootModel, values, rootModel, findId(values), guardedModel);
  }

  @SuppressWarnings("unchecked")
  protected void checkNestedValues(
      Class<?> model,
      Map<String, Object> values,
      Class<?> rootModel,
      Long rootId,
      Class<? extends Model> guardedModel)
      throws AxelorException {
    Mapper mapper = Mapper.of(model);
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      Property property = mapper.getProperty(entry.getKey());
      if (property == null || property.getTarget() == null) {
        continue;
      }
      Object value = entry.getValue();
      if (property.isCollection() && value instanceof Collection<?> items) {
        for (Object item : items) {
          if (item instanceof Map<?, ?> itemValues) {
            checkNestedRecord(
                property.getTarget(),
                (Map<String, Object>) itemValues,
                property.getMappedBy(),
                rootModel,
                rootId,
                guardedModel);
          }
        }
      } else if (property.isReference() && value instanceof Map<?, ?> referenceValues) {
        checkNestedRecord(
            property.getTarget(),
            (Map<String, Object>) referenceValues,
            null,
            rootModel,
            rootId,
            guardedModel);
      }
    }
  }

  protected void checkNestedRecord(
      Class<?> model,
      Map<String, Object> values,
      String mappedBy,
      Class<?> rootModel,
      Long rootId,
      Class<? extends Model> guardedModel)
      throws AxelorException {
    Long id = findId(values);
    if (isNotEdited(model, id, values, rootModel, rootId)) {
      return;
    }
    Map<String, Object> editedValues = values;
    if (mappedBy != null && values.containsKey(mappedBy)) {
      editedValues = new HashMap<>(values);
      editedValues.remove(mappedBy);
    }
    if (guardedModel.isAssignableFrom(model)) {
      checkStatusUnchanged(JpaRepository.of(guardedModel), editedValues);
    }
    checkNestedValues(model, editedValues, rootModel, rootId, guardedModel);
  }

  protected boolean isNotEdited(
      Class<?> model, Long id, Map<String, Object> values, Class<?> rootModel, Long rootId) {
    return id != null
        && (values.get(VERSION) == null || (model.equals(rootModel) && id.equals(rootId)));
  }

  @Override
  public void checkMassUpdateStatusUnchanged(Map<String, Object> values) throws AxelorException {
    if (values == null || !values.containsKey(STATUS_SELECT)) {
      return;
    }
    throw new AxelorException(
        TraceBackRepository.CATEGORY_INCONSISTENCY,
        I18n.get(BaseExceptionMessage.WORKFLOW_STATUS_CHANGE_NOT_ALLOWED));
  }

  /** Same parsing as JPA.edit: a missing, null or non-positive id is a new record. */
  protected Long findId(Map<String, Object> values) {
    Object id = values.get(ID);
    if (id == null) {
      return null;
    }
    long value = Long.parseLong(id.toString());
    return value > 0 ? value : null;
  }

  protected Integer toInteger(Object value) {
    if (value == null) {
      return null;
    }
    return value instanceof Number number ? number.intValue() : Integer.valueOf(value.toString());
  }
}
