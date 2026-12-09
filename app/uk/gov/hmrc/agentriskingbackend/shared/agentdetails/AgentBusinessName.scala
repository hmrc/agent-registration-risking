/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.agentriskingbackend.shared.agentdetails

import play.api.libs.json.Format
import play.api.libs.json.Json

final case class AgentBusinessName(
  agentBusinessName: String,
  otherAgentBusinessName: Option[String]
):
  def getAgentBusinessName: String = otherAgentBusinessName
    .getOrElse(agentBusinessName)

object AgentBusinessName:

  val regex = "^[A-Za-z0-9 -,.'/]*$" // the DesTextRegex from agent-subscription-frontend without ampersands as they are always stripped out from business names
  def isValidEntry(value: String): Boolean = value.matches(regex)
  given format: Format[AgentBusinessName] = Json.format[AgentBusinessName]
