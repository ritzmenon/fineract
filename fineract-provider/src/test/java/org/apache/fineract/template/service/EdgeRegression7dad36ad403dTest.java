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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.apache.fineract.command.jdbc.store.mapping.CommandMapper;
import org.apache.fineract.infrastructure.core.exception.PlatformApiDataValidationException;
import org.apache.fineract.infrastructure.core.exceptionmapper.PlatformApiDataValidationExceptionMapper;
import org.apache.fineract.template.data.TemplateCreateRequest;
import org.apache.fineract.template.domain.TemplateRepository;
import org.apache.fineract.template.mapper.TemplateMapper;
import org.apache.fineract.template.mapper.TemplateMapperDataMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EdgeRegression7dad36ad403dTest {

    @Mock
    private CommandMapper commandMapper;

    @Mock
    private TemplateRepository templateRepository;

    @Mock
    private TemplateMapper templateMapper;

    @Mock
    private TemplateMapperDataMapper templateMapperDataMapper;

    @InjectMocks
    private TemplateDomainServiceImpl service;

    @Test
    void createTemplateWithInvalidEntityIndexMapsToBadRequest() {
        TemplateCreateRequest request = new TemplateCreateRequest();
        request.setType(0);
        request.setEntity(99);
        request.setText("text");

        Throwable thrown = catchThrowable(() -> service.createTemplate(request));

        assertThat(new PlatformApiDataValidationExceptionMapper().toResponse((PlatformApiDataValidationException) thrown).getStatus()).isEqualTo(400);
    }
}
