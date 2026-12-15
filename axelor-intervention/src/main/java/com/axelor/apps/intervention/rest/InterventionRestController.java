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
package com.axelor.apps.intervention.rest;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.intervention.db.Intervention;
import com.axelor.apps.intervention.rest.dto.InterventionEquipmentPutRequest;
import com.axelor.apps.intervention.rest.dto.InterventionResponse;
import com.axelor.apps.intervention.rest.dto.InterventionStatusPutRequest;
import com.axelor.apps.intervention.service.InterventionRestService;
import com.axelor.apps.intervention.translation.ITranslation;
import com.axelor.db.JPA;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.utils.api.HttpExceptionHandler;
import com.axelor.utils.api.ObjectFinder;
import com.axelor.utils.api.RequestValidator;
import com.axelor.utils.api.ResponseConstructor;
import com.axelor.utils.api.SecurityCheck;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/aos/intervention")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class InterventionRestController {
  @Operation(
      summary = "Update intervention status",
      tags = {"Intervention"})
  @Path("/status/{interventionId}")
  @PUT
  @HttpExceptionHandler
  public Response updateInterventionStatus(
      @PathParam("interventionId") Long interventionId, InterventionStatusPutRequest request)
      throws AxelorException {
    new SecurityCheck().writeAccess(Intervention.class, interventionId).check();
    RequestValidator.validateBody(request);

    InterventionRestService interventionRestService = Beans.get(InterventionRestService.class);
    Intervention intervention =
        ObjectFinder.find(Intervention.class, interventionId, request.getVersion());
    interventionRestService.updateStatus(request, intervention);
    JPA.refresh(intervention);

    return ResponseConstructor.build(
        Response.Status.OK,
        I18n.get(ITranslation.INTERVENTION_STATUS_UPDATED),
        new InterventionResponse(intervention));
  }

  @Operation(
      summary = "Add equipment to intervention",
      tags = {"Intervention"})
  @Path("/add-equipment/{interventionId}")
  @PUT
  @HttpExceptionHandler
  public Response addEquipment(
      @PathParam("interventionId") Long interventionId, InterventionEquipmentPutRequest request)
      throws AxelorException {
    new SecurityCheck().writeAccess(Intervention.class, interventionId).check();
    RequestValidator.validateBody(request);

    InterventionRestService interventionRestService = Beans.get(InterventionRestService.class);
    Intervention intervention =
        ObjectFinder.find(Intervention.class, interventionId, request.getVersion());
    intervention = interventionRestService.addEquipment(request, intervention);
    interventionRestService.updateSurvey(intervention);
    JPA.refresh(intervention);

    return ResponseConstructor.build(
        Response.Status.OK,
        I18n.get(ITranslation.EQUIPMENT_ADDED),
        new InterventionResponse(intervention));
  }

  @Operation(
      summary = "Remove equipment to intervention",
      tags = {"Intervention"})
  @Path("/remove-equipment/{interventionId}")
  @PUT
  @HttpExceptionHandler
  public Response removeEquipment(
      @PathParam("interventionId") Long interventionId, InterventionEquipmentPutRequest request)
      throws AxelorException {
    new SecurityCheck().writeAccess(Intervention.class, interventionId).check();
    RequestValidator.validateBody(request);

    InterventionRestService interventionRestService = Beans.get(InterventionRestService.class);
    Intervention intervention =
        ObjectFinder.find(Intervention.class, interventionId, request.getVersion());
    intervention = interventionRestService.removeEquipment(request, intervention);
    interventionRestService.updateSurvey(intervention);
    JPA.refresh(intervention);

    return ResponseConstructor.build(
        Response.Status.OK,
        I18n.get(ITranslation.EQUIPMENT_REMOVED),
        new InterventionResponse(intervention));
  }
}
