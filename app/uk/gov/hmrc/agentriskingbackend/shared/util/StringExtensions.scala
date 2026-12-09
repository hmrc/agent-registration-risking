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

object StringExtensions:

  extension (s: String)

    /* Removes leading/trailing spaces and replaces multiple spaces with a single space */
    inline def canonicalise: String = s.trim.replaceAll("\\s+", " ")

    inline def stripAllWhiteSpace: String = s.trim.replaceAll("\\s", "")

    /* Replaces commas with spaces and then canonicalise the string */
    inline def replaceCommasWithSpaces: String = s.replaceAll(",", " ").canonicalise
