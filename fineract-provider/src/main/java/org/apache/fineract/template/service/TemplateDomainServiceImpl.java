/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.fineract.template.service;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.fineract.command.jdbc.store.mapping.CommandMapper;
import org.apache.fineract.infrastructure.core.data.ApiParameterError;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.template.data.TemplateCreateRequest;
import org.apache.fineract.template.data.TemplateCreateResponse;
import org.apache.fineract.template.data.TemplateData;
import org.apache.fineract.template.data.TemplateDeleteRequest;
import org.apache.fineract.template.data.TemplateDeleteResponse;
import org.apache.fineract.template.data.TemplateUpdateRequest;
import org.apache.fineract.template.data.TemplateUpdateResponse;
import org.apache.fineract.template.domain.Template;
import org.apache.fineract.template.domain.TemplateEntity;
import org.apache.fineract.template.domain.TemplateRepository;
import org.apache.fineract.template.domain.TemplateType;
import org.apache.fineract.template.exception.TemplateNotFoundException;
import org.apache.fineract.template.exception.TemplateTypeInvalidException;
import org.apache.fineract.template.mapper.TemplateMapper;
import org.apache.fineract.template.mapper.TemplateMapperDataMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@ConditionalOnMissingBean(value = TemplateDomainService.class, ignored = TemplateDomainServiceImpl.class)
public class TemplateDomainServiceImpl implements TemplateDomainService {

    private final CommandMapper commandMapper;

    private final TemplateRepository templateRepository;
    private final TemplateMapper templateMapper;
    private final TemplateMapperDataMapper templateMapperDataMapper;

    @Override
    public List<TemplateData> getAll() {
        return templateMapper.map(templateRepository.findAll());
    }

    @Override
    public TemplateData findOneById(final Long id) {
        return templateRepository.findById(id).map(templateMapper::map).orElseThrow(() -> new TemplateNotFoundException(id));
    }

    @Override
    public List<TemplateData> getTemplate(String key, String templateName) {
        return templateMapper.map(templateRepository.findByTemplateMapper(key, templateName));
    }

    @Transactional
    @Override
    public TemplateCreateResponse createTemplate(TemplateCreateRequest request) {
        validateRequest(request.getName(), request.getText(), request.getType(), request.getEntity());

        var template = new Template().setName(request.getName()).setType(TemplateType.values()[request.getType()])
                .setEntity(TemplateEntity.values()[request.getEntity()]).setText(request.getText());

        try {
            templateRepository.saveAndFlush(template);
        } catch (DataIntegrityViolationException e) {
            throw new PlatformApiDataValidationException("error.msg.template.data.integrity", "Template data violates database constraints",
                    List.of(ApiParameterError.generalError("error.msg.template.data.integrity", "Template data violates database constraints")), e);
        }

        return TemplateCreateResponse.builder().resourceId(template.getId()).build();
    }

    @Transactional
    @Override
    public TemplateUpdateResponse updateTemplate(TemplateUpdateRequest request) {
        validateRequest(request.getName(), request.getText(), request.getType(), request.getEntity());

        var template = templateRepository.findById(request.getId()).orElseThrow(() -> new TemplateNotFoundException(request.getId()));
        template.setName(request.getName());
        template.setText(request.getText());
        template.setEntity(TemplateEntity.values()[request.getEntity()]);

        switch (request.getType()) {
            case 0:
                template.setType(TemplateType.DOCUMENT);
            break;
            case 2:
                template.setType(TemplateType.SMS);
            break;
            default:
                throw new TemplateTypeInvalidException(request.getType());
        }

        template.setMappers(templateMapperDataMapper.map(request.getMappers()));

        try {
            this.templateRepository.saveAndFlush(template);
        } catch (DataIntegrityViolationException e) {
            throw new PlatformApiDataValidationException("error.msg.template.data.integrity", "Template data violates database constraints",
                    List.of(ApiParameterError.generalError("error.msg.template.data.integrity", "Template data violates database constraints")), e);
        }

        return TemplateUpdateResponse.builder().resourceId(request.getId()).build();
    }

    @Transactional
    @Override
    public TemplateDeleteResponse removeTemplate(TemplateDeleteRequest request) {
        var template = templateRepository.findById(request.getId()).orElseThrow(() -> new TemplateNotFoundException(request.getId()));

        this.templateRepository.delete(template);

        return TemplateDeleteResponse.builder().resourceId(request.getId()).build();
    }

    @Override
    public List<TemplateData> getAllByEntityAndType(final TemplateEntity entity, final TemplateType type) {
        return templateMapper.map(templateRepository.findByEntityAndType(entity, type));
    }

    private void validateRequest(String name, String text, Integer type, Integer entity) {
        List<ApiParameterError> errors = new ArrayList<>();

        if (name == null || name.isBlank()) {
            errors.add(ApiParameterError.parameterError("error.msg.template.name.required", "Template name must be provided", "name"));
        }
        if (text == null || text.isBlank()) {
            errors.add(ApiParameterError.parameterError("error.msg.template.text.required", "Template text must be provided", "text"));
        }
        if (type == null || type < 0 || type >= TemplateType.values().length) {
            errors.add(ApiParameterError.parameterError("error.msg.template.type.invalid", "Template type is invalid", "type"));
        }
        if (entity == null || entity < 0 || entity >= TemplateEntity.values().length) {
            errors.add(ApiParameterError.parameterError("error.msg.template.entity.invalid", "Template entity is invalid", "entity"));
        }

        if (!errors.isEmpty()) {
            throw new PlatformApiDataValidationException("error.msg.validation.errors.exist", "Template validation errors exist", errors);
        }
    }
}
