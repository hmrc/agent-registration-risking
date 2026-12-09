/*
 * Copyright 2026 HM Revenue & Customs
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

package uk.gov.hmrc.agentriskingbackend.shared.util

import play.api.libs.json.*
import sttp.model.Uri

object UriFormat:

  given uriFormat: Format[Uri] =
    new Format[Uri]:
      override def reads(json: JsValue): JsResult[Uri] = json
        .validate[String]
        .flatMap(s =>
          Uri.parse(s).fold(
            (errorMessage: String) =>
              JsError(Seq(JsPath() -> Seq(JsonValidationError(
                "error.expected.uri",
                s,
                errorMessage
              )))),
            uri => JsSuccess(uri)
          )
        )

      override def writes(uri: Uri): JsValue = JsString(uri.toString)
