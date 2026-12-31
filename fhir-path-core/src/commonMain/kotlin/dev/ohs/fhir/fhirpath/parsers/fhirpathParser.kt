/*
 * Copyright 2026 Open Health Stack Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.ohs.fhir.fhirpath.parsers

import org.antlr.v4.kotlinruntime.*
import org.antlr.v4.kotlinruntime.atn.*
import org.antlr.v4.kotlinruntime.atn.ATN.Companion.INVALID_ALT_NUMBER
import org.antlr.v4.kotlinruntime.dfa.*
import org.antlr.v4.kotlinruntime.misc.*
import org.antlr.v4.kotlinruntime.tree.*

@Suppress(
  // This is required as we are using a custom JsName alias that is not recognized by the IDE.
  // No name clashes will happen tho.
  "JS_NAME_CLASH",
  "UNUSED_VARIABLE",
  "ClassName",
  "FunctionName",
  "LocalVariableName",
  "ConstPropertyName",
  "ConvertSecondaryConstructorToPrimary",
  "CanBeVal",
)
internal open class fhirpathParser(input: TokenStream) : Parser(input) {
  private companion object {
    init {
      RuntimeMetaData.checkVersion("4.13.1", RuntimeMetaData.runtimeVersion)
    }

    private const val SERIALIZED_ATN: String =
      "\u0004\u0001\u0046\u00c9\u0002\u0000\u0007\u0000\u0002\u0001\u0007\u0001\u0002\u0002\u0007\u0002\u0002\u0003\u0007\u0003\u0002\u0004\u0007\u0004\u0002\u0005\u0007\u0005\u0002\u0006\u0007\u0006\u0002\u0007\u0007\u0007\u0002\u0008\u0007\u0008\u0002\u0009\u0007\u0009\u0002\u000a\u0007\u000a\u0002\u000b\u0007\u000b\u0002\u000c\u0007\u000c\u0002\u000d\u0007\u000d\u0002\u000e\u0007\u000e\u0002\u000f\u0007\u000f\u0002\u0010\u0007\u0010\u0002\u0011\u0007\u0011\u0001\u0000\u0001\u0000\u0001\u0000\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0003\u0001\u002c\u0008\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0005\u0001\u0054\u0008\u0001\u000a\u0001\u000c\u0001\u0057\u0009\u0001\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0003\u0002\u0061\u0008\u0002\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0001\u0003\u0003\u0003\u006d\u0008\u0003\u0001\u0004\u0001\u0004\u0001\u0004\u0003\u0004\u0072\u0008\u0004\u0001\u0005\u0001\u0005\u0001\u0005\u0001\u0005\u0001\u0005\u0003\u0005\u0079\u0008\u0005\u0001\u0006\u0001\u0006\u0001\u0006\u0001\u0006\u0001\u0006\u0005\u0006\u0080\u0008\u0006\u000a\u0006\u000c\u0006\u0083\u0009\u0006\u0003\u0006\u0085\u0008\u0006\u0001\u0006\u0001\u0006\u0001\u0006\u0001\u0006\u0003\u0006\u008b\u0008\u0006\u0001\u0006\u0001\u0006\u0003\u0006\u008f\u0008\u0006\u0001\u0007\u0001\u0007\u0003\u0007\u0093\u0008\u0007\u0001\u0008\u0001\u0008\u0001\u0008\u0005\u0008\u0098\u0008\u0008\u000a\u0008\u000c\u0008\u009b\u0009\u0008\u0001\u0009\u0001\u0009\u0001\u0009\u0001\u0009\u0001\u0009\u0001\u0009\u0005\u0009\u00a3\u0008\u0009\u000a\u0009\u000c\u0009\u00a6\u0009\u0009\u0003\u0009\u00a8\u0008\u0009\u0001\u0009\u0001\u0009\u0001\u000a\u0001\u000a\u0001\u000a\u0001\u000a\u0001\u000b\u0001\u000b\u0003\u000b\u00b2\u0008\u000b\u0001\u000c\u0001\u000c\u0001\u000c\u0003\u000c\u00b7\u0008\u000c\u0001\u000d\u0001\u000d\u0001\u000e\u0001\u000e\u0001\u000f\u0001\u000f\u0001\u0010\u0001\u0010\u0001\u0010\u0005\u0010\u00c2\u0008\u0010\u000a\u0010\u000c\u0010\u00c5\u0009\u0010\u0001\u0011\u0001\u0011\u0001\u0011\u0000\u0001\u0002\u0012\u0000\u0002\u0004\u0006\u0008\u000a\u000c\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e\u0020\u0022\u0000\u000e\u0001\u0000\u0004\u0005\u0001\u0000\u0006\u0009\u0002\u0000\u0004\u0005\u000a\u000a\u0001\u0000\u000e\u0011\u0001\u0000\u0012\u0015\u0001\u0000\u0016\u0017\u0001\u0000\u0019\u001a\u0001\u0000\u000b\u000c\u0001\u0000\u0020\u0021\u0001\u0000\u0041\u0042\u0001\u0000\u0028\u0029\u0001\u0000\u002b\u0032\u0001\u0000\u0033\u003a\u0005\u0000\u000b\u000c\u0016\u0017\u0026\u0026\u0028\u0029\u003e\u003f\u00e0\u0000\u0024\u0001\u0000\u0000\u0000\u0002\u002b\u0001\u0000\u0000\u0000\u0004\u0060\u0001\u0000\u0000\u0000\u0006\u006c\u0001\u0000\u0000\u0000\u0008\u006e\u0001\u0000\u0000\u0000\u000a\u0078\u0001\u0000\u0000\u0000\u000c\u008e\u0001\u0000\u0000\u0000\u000e\u0090\u0001\u0000\u0000\u0000\u0010\u0094\u0001\u0000\u0000\u0000\u0012\u009c\u0001\u0000\u0000\u0000\u0014\u00ab\u0001\u0000\u0000\u0000\u0016\u00af\u0001\u0000\u0000\u0000\u0018\u00b6\u0001\u0000\u0000\u0000\u001a\u00b8\u0001\u0000\u0000\u0000\u001c\u00ba\u0001\u0000\u0000\u0000\u001e\u00bc\u0001\u0000\u0000\u0000\u0020\u00be\u0001\u0000\u0000\u0000\u0022\u00c6\u0001\u0000\u0000\u0000\u0024\u0025\u0003\u0002\u0001\u0000\u0025\u0026\u0005\u0000\u0000\u0001\u0026\u0001\u0001\u0000\u0000\u0000\u0027\u0028\u0006\u0001\uffff\uffff\u0000\u0028\u002c\u0003\u0004\u0002\u0000\u0029\u002a\u0007\u0000\u0000\u0000\u002a\u002c\u0003\u0002\u0001\u000b\u002b\u0027\u0001\u0000\u0000\u0000\u002b\u0029\u0001\u0000\u0000\u0000\u002c\u0055\u0001\u0000\u0000\u0000\u002d\u002e\u000a\u000a\u0000\u0000\u002e\u002f\u0007\u0001\u0000\u0000\u002f\u0054\u0003\u0002\u0001\u000b\u0030\u0031\u000a\u0009\u0000\u0000\u0031\u0032\u0007\u0002\u0000\u0000\u0032\u0054\u0003\u0002\u0001\u000a\u0033\u0034\u000a\u0007\u0000\u0000\u0034\u0035\u0005\u000d\u0000\u0000\u0035\u0054\u0003\u0002\u0001\u0008\u0036\u0037\u000a\u0006\u0000\u0000\u0037\u0038\u0007\u0003\u0000\u0000\u0038\u0054\u0003\u0002\u0001\u0007\u0039\u003a\u000a\u0005\u0000\u0000\u003a\u003b\u0007\u0004\u0000\u0000\u003b\u0054\u0003\u0002\u0001\u0006\u003c\u003d\u000a\u0004\u0000\u0000\u003d\u003e\u0007\u0005\u0000\u0000\u003e\u0054\u0003\u0002\u0001\u0005\u003f\u0040\u000a\u0003\u0000\u0000\u0040\u0041\u0005\u0018\u0000\u0000\u0041\u0054\u0003\u0002\u0001\u0004\u0042\u0043\u000a\u0002\u0000\u0000\u0043\u0044\u0007\u0006\u0000\u0000\u0044\u0054\u0003\u0002\u0001\u0003\u0045\u0046\u000a\u0001\u0000\u0000\u0046\u0047\u0005\u001b\u0000\u0000\u0047\u0054\u0003\u0002\u0001\u0002\u0048\u0049\u000a\u000d\u0000\u0000\u0049\u004a\u0005\u0001\u0000\u0000\u004a\u0054\u0003\u000a\u0005\u0000\u004b\u004c\u000a\u000c\u0000\u0000\u004c\u004d\u0005\u0002\u0000\u0000\u004d\u004e\u0003\u0002\u0001\u0000\u004e\u004f\u0005\u0003\u0000\u0000\u004f\u0054\u0001\u0000\u0000\u0000\u0050\u0051\u000a\u0008\u0000\u0000\u0051\u0052\u0007\u0007\u0000\u0000\u0052\u0054\u0003\u001e\u000f\u0000\u0053\u002d\u0001\u0000\u0000\u0000\u0053\u0030\u0001\u0000\u0000\u0000\u0053\u0033\u0001\u0000\u0000\u0000\u0053\u0036\u0001\u0000\u0000\u0000\u0053\u0039\u0001\u0000\u0000\u0000\u0053\u003c\u0001\u0000\u0000\u0000\u0053\u003f\u0001\u0000\u0000\u0000\u0053\u0042\u0001\u0000\u0000\u0000\u0053\u0045\u0001\u0000\u0000\u0000\u0053\u0048\u0001\u0000\u0000\u0000\u0053\u004b\u0001\u0000\u0000\u0000\u0053\u0050\u0001\u0000\u0000\u0000\u0054\u0057\u0001\u0000\u0000\u0000\u0055\u0053\u0001\u0000\u0000\u0000\u0055\u0056\u0001\u0000\u0000\u0000\u0056\u0003\u0001\u0000\u0000\u0000\u0057\u0055\u0001\u0000\u0000\u0000\u0058\u0061\u0003\u000a\u0005\u0000\u0059\u0061\u0003\u0006\u0003\u0000\u005a\u0061\u0003\u0008\u0004\u0000\u005b\u005c\u0005\u001c\u0000\u0000\u005c\u005d\u0003\u0002\u0001\u0000\u005d\u005e\u0005\u001d\u0000\u0000\u005e\u0061\u0001\u0000\u0000\u0000\u005f\u0061\u0003\u0012\u0009\u0000\u0060\u0058\u0001\u0000\u0000\u0000\u0060\u0059\u0001\u0000\u0000\u0000\u0060\u005a\u0001\u0000\u0000\u0000\u0060\u005b\u0001\u0000\u0000\u0000\u0060\u005f\u0001\u0000\u0000\u0000\u0061\u0005\u0001\u0000\u0000\u0000\u0062\u0063\u0005\u001e\u0000\u0000\u0063\u006d\u0005\u001f\u0000\u0000\u0064\u006d\u0007\u0008\u0000\u0000\u0065\u006d\u0005\u0040\u0000\u0000\u0066\u006d\u0007\u0009\u0000\u0000\u0067\u006d\u0005\u0043\u0000\u0000\u0068\u006d\u0005\u003b\u0000\u0000\u0069\u006d\u0005\u003c\u0000\u0000\u006a\u006d\u0005\u003d\u0000\u0000\u006b\u006d\u0003\u0016\u000b\u0000\u006c\u0062\u0001\u0000\u0000\u0000\u006c\u0064\u0001\u0000\u0000\u0000\u006c\u0065\u0001\u0000\u0000\u0000\u006c\u0066\u0001\u0000\u0000\u0000\u006c\u0067\u0001\u0000\u0000\u0000\u006c\u0068\u0001\u0000\u0000\u0000\u006c\u0069\u0001\u0000\u0000\u0000\u006c\u006a\u0001\u0000\u0000\u0000\u006c\u006b\u0001\u0000\u0000\u0000\u006d\u0007\u0001\u0000\u0000\u0000\u006e\u0071\u0005\u0022\u0000\u0000\u006f\u0072\u0003\u0022\u0011\u0000\u0070\u0072\u0005\u0040\u0000\u0000\u0071\u006f\u0001\u0000\u0000\u0000\u0071\u0070\u0001\u0000\u0000\u0000\u0072\u0009\u0001\u0000\u0000\u0000\u0073\u0079\u0003\u0022\u0011\u0000\u0074\u0079\u0003\u000c\u0006\u0000\u0075\u0079\u0005\u0023\u0000\u0000\u0076\u0079\u0005\u0024\u0000\u0000\u0077\u0079\u0005\u0025\u0000\u0000\u0078\u0073\u0001\u0000\u0000\u0000\u0078\u0074\u0001\u0000\u0000\u0000\u0078\u0075\u0001\u0000\u0000\u0000\u0078\u0076\u0001\u0000\u0000\u0000\u0078\u0077\u0001\u0000\u0000\u0000\u0079\u000b\u0001\u0000\u0000\u0000\u007a\u007b\u0005\u0026\u0000\u0000\u007b\u0084\u0005\u001c\u0000\u0000\u007c\u0081\u0003\u000e\u0007\u0000\u007d\u007e\u0005\u0027\u0000\u0000\u007e\u0080\u0003\u000e\u0007\u0000\u007f\u007d\u0001\u0000\u0000\u0000\u0080\u0083\u0001\u0000\u0000\u0000\u0081\u007f\u0001\u0000\u0000\u0000\u0081\u0082\u0001\u0000\u0000\u0000\u0082\u0085\u0001\u0000\u0000\u0000\u0083\u0081\u0001\u0000\u0000\u0000\u0084\u007c\u0001\u0000\u0000\u0000\u0084\u0085\u0001\u0000\u0000\u0000\u0085\u0086\u0001\u0000\u0000\u0000\u0086\u008f\u0005\u001d\u0000\u0000\u0087\u0088\u0003\u0022\u0011\u0000\u0088\u008a\u0005\u001c\u0000\u0000\u0089\u008b\u0003\u0010\u0008\u0000\u008a\u0089\u0001\u0000\u0000\u0000\u008a\u008b\u0001\u0000\u0000\u0000\u008b\u008c\u0001\u0000\u0000\u0000\u008c\u008d\u0005\u001d\u0000\u0000\u008d\u008f\u0001\u0000\u0000\u0000\u008e\u007a\u0001\u0000\u0000\u0000\u008e\u0087\u0001\u0000\u0000\u0000\u008f\u000d\u0001\u0000\u0000\u0000\u0090\u0092\u0003\u0002\u0001\u0000\u0091\u0093\u0007\u000a\u0000\u0000\u0092\u0091\u0001\u0000\u0000\u0000\u0092\u0093\u0001\u0000\u0000\u0000\u0093\u000f\u0001\u0000\u0000\u0000\u0094\u0099\u0003\u0002\u0001\u0000\u0095\u0096\u0005\u0027\u0000\u0000\u0096\u0098\u0003\u0002\u0001\u0000\u0097\u0095\u0001\u0000\u0000\u0000\u0098\u009b\u0001\u0000\u0000\u0000\u0099\u0097\u0001\u0000\u0000\u0000\u0099\u009a\u0001\u0000\u0000\u0000\u009a\u0011\u0001\u0000\u0000\u0000\u009b\u0099\u0001\u0000\u0000\u0000\u009c\u009d\u0003\u0020\u0010\u0000\u009d\u00a7\u0005\u001e\u0000\u0000\u009e\u00a8\u0005\u002a\u0000\u0000\u009f\u00a4\u0003\u0014\u000a\u0000\u00a0\u00a1\u0005\u0027\u0000\u0000\u00a1\u00a3\u0003\u0014\u000a\u0000\u00a2\u00a0\u0001\u0000\u0000\u0000\u00a3\u00a6\u0001\u0000\u0000\u0000\u00a4\u00a2\u0001\u0000\u0000\u0000\u00a4\u00a5\u0001\u0000\u0000\u0000\u00a5\u00a8\u0001\u0000\u0000\u0000\u00a6\u00a4\u0001\u0000\u0000\u0000\u00a7\u009e\u0001\u0000\u0000\u0000\u00a7\u009f\u0001\u0000\u0000\u0000\u00a8\u00a9\u0001\u0000\u0000\u0000\u00a9\u00aa\u0005\u001f\u0000\u0000\u00aa\u0013\u0001\u0000\u0000\u0000\u00ab\u00ac\u0003\u0022\u0011\u0000\u00ac\u00ad\u0005\u002a\u0000\u0000\u00ad\u00ae\u0003\u0002\u0001\u0000\u00ae\u0015\u0001\u0000\u0000\u0000\u00af\u00b1\u0007\u0009\u0000\u0000\u00b0\u00b2\u0003\u0018\u000c\u0000\u00b1\u00b0\u0001\u0000\u0000\u0000\u00b1\u00b2\u0001\u0000\u0000\u0000\u00b2\u0017\u0001\u0000\u0000\u0000\u00b3\u00b7\u0003\u001a\u000d\u0000\u00b4\u00b7\u0003\u001c\u000e\u0000\u00b5\u00b7\u0005\u0040\u0000\u0000\u00b6\u00b3\u0001\u0000\u0000\u0000\u00b6\u00b4\u0001\u0000\u0000\u0000\u00b6\u00b5\u0001\u0000\u0000\u0000\u00b7\u0019\u0001\u0000\u0000\u0000\u00b8\u00b9\u0007\u000b\u0000\u0000\u00b9\u001b\u0001\u0000\u0000\u0000\u00ba\u00bb\u0007\u000c\u0000\u0000\u00bb\u001d\u0001\u0000\u0000\u0000\u00bc\u00bd\u0003\u0020\u0010\u0000\u00bd\u001f\u0001\u0000\u0000\u0000\u00be\u00c3\u0003\u0022\u0011\u0000\u00bf\u00c0\u0005\u0001\u0000\u0000\u00c0\u00c2\u0003\u0022\u0011\u0000\u00c1\u00bf\u0001\u0000\u0000\u0000\u00c2\u00c5\u0001\u0000\u0000\u0000\u00c3\u00c1\u0001\u0000\u0000\u0000\u00c3\u00c4\u0001\u0000\u0000\u0000\u00c4\u0021\u0001\u0000\u0000\u0000\u00c5\u00c3\u0001\u0000\u0000\u0000\u00c6\u00c7\u0007\u000d\u0000\u0000\u00c7\u0023\u0001\u0000\u0000\u0000\u0012\u002b\u0053\u0055\u0060\u006c\u0071\u0078\u0081\u0084\u008a\u008e\u0092\u0099\u00a4\u00a7\u00b1\u00b6\u00c3"

    private val ATN = ATNDeserializer().deserialize(SERIALIZED_ATN.toCharArray())

    private val DECISION_TO_DFA =
      Array(ATN.numberOfDecisions) { DFA(ATN.getDecisionState(it)!!, it) }

    private val SHARED_CONTEXT_CACHE = PredictionContextCache()
    private val RULE_NAMES: Array<String> =
      arrayOf(
        "entireExpression",
        "expression",
        "term",
        "literal",
        "externalConstant",
        "invocation",
        "function",
        "sortArgument",
        "paramList",
        "instanceSelector",
        "instanceElementSelector",
        "quantity",
        "unit",
        "dateTimePrecision",
        "pluralDateTimePrecision",
        "typeSpecifier",
        "qualifiedIdentifier",
        "identifier",
      )

    private val LITERAL_NAMES: Array<String?> =
      arrayOf(
        null,
        "'.'",
        "'['",
        "']'",
        "'+'",
        "'-'",
        "'*'",
        "'/'",
        "'div'",
        "'mod'",
        "'&'",
        "'is'",
        "'as'",
        "'|'",
        "'<='",
        "'<'",
        "'>'",
        "'>='",
        "'='",
        "'~'",
        "'!='",
        "'!~'",
        "'in'",
        "'contains'",
        "'and'",
        "'or'",
        "'xor'",
        "'implies'",
        "'('",
        "')'",
        "'{'",
        "'}'",
        "'true'",
        "'false'",
        "'%'",
        "'\$this'",
        "'\$index'",
        "'\$total'",
        "'sort'",
        "','",
        "'asc'",
        "'desc'",
        "':'",
        "'year'",
        "'month'",
        "'week'",
        "'day'",
        "'hour'",
        "'minute'",
        "'second'",
        "'millisecond'",
        "'years'",
        "'months'",
        "'weeks'",
        "'days'",
        "'hours'",
        "'minutes'",
        "'seconds'",
        "'milliseconds'",
      )

    private val SYMBOLIC_NAMES: Array<String?> =
      arrayOf(
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        "DATE",
        "DATETIME",
        "TIME",
        "IDENTIFIER",
        "DELIMITEDIDENTIFIER",
        "STRING",
        "INTEGER",
        "DECIMAL",
        "LONGNUMBER",
        "WS",
        "COMMENT",
        "LINE_COMMENT",
      )

    private val VOCABULARY = VocabularyImpl(LITERAL_NAMES, SYMBOLIC_NAMES)

    private val TOKEN_NAMES: Array<String> =
      Array(SYMBOLIC_NAMES.size) {
        VOCABULARY.getLiteralName(it) ?: VOCABULARY.getSymbolicName(it) ?: "<INVALID>"
      }
  }

  public object Tokens {
    public const val EOF: Int = -1
    public const val T__0: Int = 1
    public const val T__1: Int = 2
    public const val T__2: Int = 3
    public const val T__3: Int = 4
    public const val T__4: Int = 5
    public const val T__5: Int = 6
    public const val T__6: Int = 7
    public const val T__7: Int = 8
    public const val T__8: Int = 9
    public const val T__9: Int = 10
    public const val T__10: Int = 11
    public const val T__11: Int = 12
    public const val T__12: Int = 13
    public const val T__13: Int = 14
    public const val T__14: Int = 15
    public const val T__15: Int = 16
    public const val T__16: Int = 17
    public const val T__17: Int = 18
    public const val T__18: Int = 19
    public const val T__19: Int = 20
    public const val T__20: Int = 21
    public const val T__21: Int = 22
    public const val T__22: Int = 23
    public const val T__23: Int = 24
    public const val T__24: Int = 25
    public const val T__25: Int = 26
    public const val T__26: Int = 27
    public const val T__27: Int = 28
    public const val T__28: Int = 29
    public const val T__29: Int = 30
    public const val T__30: Int = 31
    public const val T__31: Int = 32
    public const val T__32: Int = 33
    public const val T__33: Int = 34
    public const val T__34: Int = 35
    public const val T__35: Int = 36
    public const val T__36: Int = 37
    public const val T__37: Int = 38
    public const val T__38: Int = 39
    public const val T__39: Int = 40
    public const val T__40: Int = 41
    public const val T__41: Int = 42
    public const val T__42: Int = 43
    public const val T__43: Int = 44
    public const val T__44: Int = 45
    public const val T__45: Int = 46
    public const val T__46: Int = 47
    public const val T__47: Int = 48
    public const val T__48: Int = 49
    public const val T__49: Int = 50
    public const val T__50: Int = 51
    public const val T__51: Int = 52
    public const val T__52: Int = 53
    public const val T__53: Int = 54
    public const val T__54: Int = 55
    public const val T__55: Int = 56
    public const val T__56: Int = 57
    public const val T__57: Int = 58
    public const val DATE: Int = 59
    public const val DATETIME: Int = 60
    public const val TIME: Int = 61
    public const val IDENTIFIER: Int = 62
    public const val DELIMITEDIDENTIFIER: Int = 63
    public const val STRING: Int = 64
    public const val INTEGER: Int = 65
    public const val DECIMAL: Int = 66
    public const val LONGNUMBER: Int = 67
    public const val WS: Int = 68
    public const val COMMENT: Int = 69
    public const val LINE_COMMENT: Int = 70
  }

  public object Rules {
    public const val EntireExpression: Int = 0
    public const val Expression: Int = 1
    public const val Term: Int = 2
    public const val Literal: Int = 3
    public const val ExternalConstant: Int = 4
    public const val Invocation: Int = 5
    public const val Function: Int = 6
    public const val SortArgument: Int = 7
    public const val ParamList: Int = 8
    public const val InstanceSelector: Int = 9
    public const val InstanceElementSelector: Int = 10
    public const val Quantity: Int = 11
    public const val Unit: Int = 12
    public const val DateTimePrecision: Int = 13
    public const val PluralDateTimePrecision: Int = 14
    public const val TypeSpecifier: Int = 15
    public const val QualifiedIdentifier: Int = 16
    public const val Identifier: Int = 17
  }

  override var interpreter: ParserATNSimulator =
    @Suppress("LeakingThis") ParserATNSimulator(this, ATN, DECISION_TO_DFA, SHARED_CONTEXT_CACHE)

  override val grammarFileName: String = "fhirpath.g4"

  @Deprecated("Use vocabulary instead", replaceWith = ReplaceWith("vocabulary"))
  override val tokenNames: Array<String> = TOKEN_NAMES

  override val ruleNames: Array<String> = RULE_NAMES

  override val atn: ATN = ATN

  override val vocabulary: Vocabulary = VOCABULARY

  override val serializedATN: String = SERIALIZED_ATN

  /* Named actions */

  /* Funcs */
  public open class EntireExpressionContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.EntireExpression

    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public fun EOF(): TerminalNode = getToken(Tokens.EOF, 0)!!

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterEntireExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitEntireExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitEntireExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun entireExpression(): EntireExpressionContext {
    var _localctx = EntireExpressionContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 0, Rules.EntireExpression)

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 36
      expression(0)

      this.state = 37
      match(Tokens.EOF)
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class ExpressionContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Expression

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    public constructor() : super()

    public fun copyFrom(ctx: ExpressionContext) {
      super.copyFrom(ctx)
    }
  }

  public open class IndexerExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterIndexerExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitIndexerExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitIndexerExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class PolarityExpressionContext : ExpressionContext {
    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterPolarityExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitPolarityExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitPolarityExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class AdditiveExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterAdditiveExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitAdditiveExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitAdditiveExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class MultiplicativeExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterMultiplicativeExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitMultiplicativeExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitMultiplicativeExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class UnionExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterUnionExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitUnionExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitUnionExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class OrExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterOrExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitOrExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitOrExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class AndExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterAndExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitAndExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitAndExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class MembershipExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterMembershipExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitMembershipExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitMembershipExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class InequalityExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInequalityExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInequalityExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInequalityExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class InvocationExpressionContext : ExpressionContext {
    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public fun invocation(): InvocationContext = getRuleContext(InvocationContext::class, 0)!!

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInvocationExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInvocationExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInvocationExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class EqualityExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterEqualityExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitEqualityExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitEqualityExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class ImpliesExpressionContext : ExpressionContext {
    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterImpliesExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitImpliesExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitImpliesExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class TermExpressionContext : ExpressionContext {
    public fun term(): TermContext = getRuleContext(TermContext::class, 0)!!

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterTermExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitTermExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitTermExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class TypeExpressionContext : ExpressionContext {
    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public fun typeSpecifier(): TypeSpecifierContext =
      getRuleContext(TypeSpecifierContext::class, 0)!!

    public constructor(ctx: ExpressionContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterTypeExpression(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitTypeExpression(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitTypeExpression(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun expression(): ExpressionContext {
    return expression(0)
  }

  private fun expression(_p: Int): ExpressionContext {
    var _parentctx = context
    var _parentState = state
    var _localctx = ExpressionContext(context, _parentState)
    var _prevctx = _localctx
    var _startState = 2
    var _token: Token?
    var _ctx: RuleContext?

    enterRecursionRule(_localctx, 2, Rules.Expression, _p)
    var _la: Int

    try {
      var _alt: Int
      enterOuterAlt(_localctx, 1)
      this.state = 43
      errorHandler.sync(this)

      when (_input.LA(1)) {
        Tokens.T__10,
        Tokens.T__11,
        Tokens.T__21,
        Tokens.T__22,
        Tokens.T__27,
        Tokens.T__29,
        Tokens.T__31,
        Tokens.T__32,
        Tokens.T__33,
        Tokens.T__34,
        Tokens.T__35,
        Tokens.T__36,
        Tokens.T__37,
        Tokens.T__39,
        Tokens.T__40,
        Tokens.DATE,
        Tokens.DATETIME,
        Tokens.TIME,
        Tokens.IDENTIFIER,
        Tokens.DELIMITEDIDENTIFIER,
        Tokens.STRING,
        Tokens.INTEGER,
        Tokens.DECIMAL,
        Tokens.LONGNUMBER -> /*LL1AltBlock*/ {
          _localctx = TermExpressionContext(_localctx)
          context = _localctx
          _prevctx = _localctx

          this.state = 40
          term()
        }
        Tokens.T__3,
        Tokens.T__4 -> /*LL1AltBlock*/ {
          _localctx = PolarityExpressionContext(_localctx)
          context = _localctx
          _prevctx = _localctx
          this.state = 41
          _la = _input.LA(1)

          if (!(_la == Tokens.T__3 || _la == Tokens.T__4)) {
            errorHandler.recoverInline(this)
          } else {
            if (_input.LA(1) == Tokens.EOF) {
              isMatchedEOF = true
            }

            errorHandler.reportMatch(this)
            consume()
          }
          this.state = 42
          expression(11)
        }
        else -> throw NoViableAltException(this)
      }
      context!!.stop = _input.LT(-1)
      this.state = 85
      errorHandler.sync(this)
      _alt = interpreter.adaptivePredict(_input, 2, context)

      while (_alt != 2 && _alt != INVALID_ALT_NUMBER) {
        if (_alt == 1) {
          if (_parseListeners.isNotEmpty()) {
            triggerExitRuleEvent()
          }

          _prevctx = _localctx
          this.state = 83
          errorHandler.sync(this)

          when (interpreter.adaptivePredict(_input, 1, context)) {
            1 -> {
              _localctx =
                MultiplicativeExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 45

              if (!(precpred(context!!, 10))) {
                throw FailedPredicateException(this, "precpred(context!!, 10)")
              }
              this.state = 46
              _la = _input.LA(1)

              if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 960L) != 0L))) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 47
              expression(11)
            }
            2 -> {
              _localctx = AdditiveExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 48

              if (!(precpred(context!!, 9))) {
                throw FailedPredicateException(this, "precpred(context!!, 9)")
              }
              this.state = 49
              _la = _input.LA(1)

              if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 1072L) != 0L))) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 50
              expression(10)
            }
            3 -> {
              _localctx = UnionExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 51

              if (!(precpred(context!!, 7))) {
                throw FailedPredicateException(this, "precpred(context!!, 7)")
              }
              this.state = 52
              match(Tokens.T__12)

              this.state = 53
              expression(8)
            }
            4 -> {
              _localctx = InequalityExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 54

              if (!(precpred(context!!, 6))) {
                throw FailedPredicateException(this, "precpred(context!!, 6)")
              }
              this.state = 55
              _la = _input.LA(1)

              if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 245760L) != 0L))) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 56
              expression(7)
            }
            5 -> {
              _localctx = EqualityExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 57

              if (!(precpred(context!!, 5))) {
                throw FailedPredicateException(this, "precpred(context!!, 5)")
              }
              this.state = 58
              _la = _input.LA(1)

              if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 3932160L) != 0L))) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 59
              expression(6)
            }
            6 -> {
              _localctx = MembershipExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 60

              if (!(precpred(context!!, 4))) {
                throw FailedPredicateException(this, "precpred(context!!, 4)")
              }
              this.state = 61
              _la = _input.LA(1)

              if (!(_la == Tokens.T__21 || _la == Tokens.T__22)) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 62
              expression(5)
            }
            7 -> {
              _localctx = AndExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 63

              if (!(precpred(context!!, 3))) {
                throw FailedPredicateException(this, "precpred(context!!, 3)")
              }
              this.state = 64
              match(Tokens.T__23)

              this.state = 65
              expression(4)
            }
            8 -> {
              _localctx = OrExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 66

              if (!(precpred(context!!, 2))) {
                throw FailedPredicateException(this, "precpred(context!!, 2)")
              }
              this.state = 67
              _la = _input.LA(1)

              if (!(_la == Tokens.T__24 || _la == Tokens.T__25)) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 68
              expression(3)
            }
            9 -> {
              _localctx = ImpliesExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 69

              if (!(precpred(context!!, 1))) {
                throw FailedPredicateException(this, "precpred(context!!, 1)")
              }
              this.state = 70
              match(Tokens.T__26)

              this.state = 71
              expression(2)
            }
            10 -> {
              _localctx = InvocationExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 72

              if (!(precpred(context!!, 13))) {
                throw FailedPredicateException(this, "precpred(context!!, 13)")
              }
              this.state = 73
              match(Tokens.T__0)

              this.state = 74
              invocation()
            }
            11 -> {
              _localctx = IndexerExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 75

              if (!(precpred(context!!, 12))) {
                throw FailedPredicateException(this, "precpred(context!!, 12)")
              }
              this.state = 76
              match(Tokens.T__1)

              this.state = 77
              expression(0)

              this.state = 78
              match(Tokens.T__2)
            }
            12 -> {
              _localctx = TypeExpressionContext(ExpressionContext(_parentctx, _parentState))
              pushNewRecursionContext(_localctx, _startState, Rules.Expression)
              this.state = 80

              if (!(precpred(context!!, 8))) {
                throw FailedPredicateException(this, "precpred(context!!, 8)")
              }
              this.state = 81
              _la = _input.LA(1)

              if (!(_la == Tokens.T__10 || _la == Tokens.T__11)) {
                errorHandler.recoverInline(this)
              } else {
                if (_input.LA(1) == Tokens.EOF) {
                  isMatchedEOF = true
                }

                errorHandler.reportMatch(this)
                consume()
              }
              this.state = 82
              typeSpecifier()
            }
          }
        }

        this.state = 87
        errorHandler.sync(this)
        _alt = interpreter.adaptivePredict(_input, 2, context)
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      unrollRecursionContexts(_parentctx)
    }

    return _localctx
  }

  public open class TermContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Term

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    public constructor() : super()

    public fun copyFrom(ctx: TermContext) {
      super.copyFrom(ctx)
    }
  }

  public open class ExternalConstantTermContext : TermContext {
    public fun externalConstant(): ExternalConstantContext =
      getRuleContext(ExternalConstantContext::class, 0)!!

    public constructor(ctx: TermContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterExternalConstantTerm(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitExternalConstantTerm(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitExternalConstantTerm(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class LiteralTermContext : TermContext {
    public fun literal(): LiteralContext = getRuleContext(LiteralContext::class, 0)!!

    public constructor(ctx: TermContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterLiteralTerm(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitLiteralTerm(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitLiteralTerm(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class ParenthesizedTermContext : TermContext {
    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public constructor(ctx: TermContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterParenthesizedTerm(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitParenthesizedTerm(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitParenthesizedTerm(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class InvocationTermContext : TermContext {
    public fun invocation(): InvocationContext = getRuleContext(InvocationContext::class, 0)!!

    public constructor(ctx: TermContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInvocationTerm(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInvocationTerm(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInvocationTerm(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class InstanceSelectorTermContext : TermContext {
    public fun instanceSelector(): InstanceSelectorContext =
      getRuleContext(InstanceSelectorContext::class, 0)!!

    public constructor(ctx: TermContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInstanceSelectorTerm(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInstanceSelectorTerm(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInstanceSelectorTerm(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun term(): TermContext {
    var _localctx = TermContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 4, Rules.Term)

    try {
      this.state = 96
      errorHandler.sync(this)

      when (interpreter.adaptivePredict(_input, 3, context)) {
        1 -> {
          _localctx = InvocationTermContext(_localctx)
          enterOuterAlt(_localctx, 1)
          this.state = 88
          invocation()
        }
        2 -> {
          _localctx = LiteralTermContext(_localctx)
          enterOuterAlt(_localctx, 2)
          this.state = 89
          literal()
        }
        3 -> {
          _localctx = ExternalConstantTermContext(_localctx)
          enterOuterAlt(_localctx, 3)
          this.state = 90
          externalConstant()
        }
        4 -> {
          _localctx = ParenthesizedTermContext(_localctx)
          enterOuterAlt(_localctx, 4)
          this.state = 91
          match(Tokens.T__27)

          this.state = 92
          expression(0)

          this.state = 93
          match(Tokens.T__28)
        }
        5 -> {
          _localctx = InstanceSelectorTermContext(_localctx)
          enterOuterAlt(_localctx, 5)
          this.state = 95
          instanceSelector()
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class LiteralContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Literal

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    public constructor() : super()

    public fun copyFrom(ctx: LiteralContext) {
      super.copyFrom(ctx)
    }
  }

  public open class TimeLiteralContext : LiteralContext {
    public fun TIME(): TerminalNode = getToken(Tokens.TIME, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterTimeLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitTimeLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitTimeLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class NullLiteralContext : LiteralContext {

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterNullLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitNullLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitNullLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class DateTimeLiteralContext : LiteralContext {
    public fun DATETIME(): TerminalNode = getToken(Tokens.DATETIME, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterDateTimeLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitDateTimeLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitDateTimeLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class StringLiteralContext : LiteralContext {
    public fun STRING(): TerminalNode = getToken(Tokens.STRING, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterStringLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitStringLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitStringLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class DateLiteralContext : LiteralContext {
    public fun DATE(): TerminalNode = getToken(Tokens.DATE, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterDateLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitDateLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitDateLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class BooleanLiteralContext : LiteralContext {

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterBooleanLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitBooleanLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitBooleanLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class NumberLiteralContext : LiteralContext {
    public fun INTEGER(): TerminalNode? = getToken(Tokens.INTEGER, 0)

    public fun DECIMAL(): TerminalNode? = getToken(Tokens.DECIMAL, 0)

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterNumberLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitNumberLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitNumberLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class LongNumberLiteralContext : LiteralContext {
    public fun LONGNUMBER(): TerminalNode = getToken(Tokens.LONGNUMBER, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterLongNumberLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitLongNumberLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitLongNumberLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class QuantityLiteralContext : LiteralContext {
    public fun quantity(): QuantityContext = getRuleContext(QuantityContext::class, 0)!!

    public constructor(ctx: LiteralContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterQuantityLiteral(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitQuantityLiteral(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitQuantityLiteral(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun literal(): LiteralContext {
    var _localctx = LiteralContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 6, Rules.Literal)
    var _la: Int

    try {
      this.state = 108
      errorHandler.sync(this)

      when (interpreter.adaptivePredict(_input, 4, context)) {
        1 -> {
          _localctx = NullLiteralContext(_localctx)
          enterOuterAlt(_localctx, 1)
          this.state = 98
          match(Tokens.T__29)

          this.state = 99
          match(Tokens.T__30)
        }
        2 -> {
          _localctx = BooleanLiteralContext(_localctx)
          enterOuterAlt(_localctx, 2)
          this.state = 100
          _la = _input.LA(1)

          if (!(_la == Tokens.T__31 || _la == Tokens.T__32)) {
            errorHandler.recoverInline(this)
          } else {
            if (_input.LA(1) == Tokens.EOF) {
              isMatchedEOF = true
            }

            errorHandler.reportMatch(this)
            consume()
          }
        }
        3 -> {
          _localctx = StringLiteralContext(_localctx)
          enterOuterAlt(_localctx, 3)
          this.state = 101
          match(Tokens.STRING)
        }
        4 -> {
          _localctx = NumberLiteralContext(_localctx)
          enterOuterAlt(_localctx, 4)
          this.state = 102
          _la = _input.LA(1)

          if (!(_la == Tokens.INTEGER || _la == Tokens.DECIMAL)) {
            errorHandler.recoverInline(this)
          } else {
            if (_input.LA(1) == Tokens.EOF) {
              isMatchedEOF = true
            }

            errorHandler.reportMatch(this)
            consume()
          }
        }
        5 -> {
          _localctx = LongNumberLiteralContext(_localctx)
          enterOuterAlt(_localctx, 5)
          this.state = 103
          match(Tokens.LONGNUMBER)
        }
        6 -> {
          _localctx = DateLiteralContext(_localctx)
          enterOuterAlt(_localctx, 6)
          this.state = 104
          match(Tokens.DATE)
        }
        7 -> {
          _localctx = DateTimeLiteralContext(_localctx)
          enterOuterAlt(_localctx, 7)
          this.state = 105
          match(Tokens.DATETIME)
        }
        8 -> {
          _localctx = TimeLiteralContext(_localctx)
          enterOuterAlt(_localctx, 8)
          this.state = 106
          match(Tokens.TIME)
        }
        9 -> {
          _localctx = QuantityLiteralContext(_localctx)
          enterOuterAlt(_localctx, 9)
          this.state = 107
          quantity()
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class ExternalConstantContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.ExternalConstant

    public fun identifier(): IdentifierContext? = getRuleContext(IdentifierContext::class, 0)

    public fun STRING(): TerminalNode? = getToken(Tokens.STRING, 0)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterExternalConstant(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitExternalConstant(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitExternalConstant(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun externalConstant(): ExternalConstantContext {
    var _localctx = ExternalConstantContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 8, Rules.ExternalConstant)

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 110
      match(Tokens.T__33)

      this.state = 113
      errorHandler.sync(this)

      when (_input.LA(1)) {
        Tokens.T__10,
        Tokens.T__11,
        Tokens.T__21,
        Tokens.T__22,
        Tokens.T__37,
        Tokens.T__39,
        Tokens.T__40,
        Tokens.IDENTIFIER,
        Tokens.DELIMITEDIDENTIFIER -> /*LL1AltBlock*/ {
          this.state = 111
          identifier()
        }
        Tokens.STRING -> /*LL1AltBlock*/ {
          this.state = 112
          match(Tokens.STRING)
        }
        else -> throw NoViableAltException(this)
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class InvocationContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Invocation

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    public constructor() : super()

    public fun copyFrom(ctx: InvocationContext) {
      super.copyFrom(ctx)
    }
  }

  public open class TotalInvocationContext : InvocationContext {

    public constructor(ctx: InvocationContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterTotalInvocation(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitTotalInvocation(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitTotalInvocation(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class ThisInvocationContext : InvocationContext {

    public constructor(ctx: InvocationContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterThisInvocation(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitThisInvocation(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitThisInvocation(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class IndexInvocationContext : InvocationContext {

    public constructor(ctx: InvocationContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterIndexInvocation(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitIndexInvocation(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitIndexInvocation(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class FunctionInvocationContext : InvocationContext {
    public fun function(): FunctionContext = getRuleContext(FunctionContext::class, 0)!!

    public constructor(ctx: InvocationContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterFunctionInvocation(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitFunctionInvocation(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitFunctionInvocation(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public open class MemberInvocationContext : InvocationContext {
    public fun identifier(): IdentifierContext = getRuleContext(IdentifierContext::class, 0)!!

    public constructor(ctx: InvocationContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterMemberInvocation(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitMemberInvocation(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitMemberInvocation(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun invocation(): InvocationContext {
    var _localctx = InvocationContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 10, Rules.Invocation)

    try {
      this.state = 120
      errorHandler.sync(this)

      when (interpreter.adaptivePredict(_input, 6, context)) {
        1 -> {
          _localctx = MemberInvocationContext(_localctx)
          enterOuterAlt(_localctx, 1)
          this.state = 115
          identifier()
        }
        2 -> {
          _localctx = FunctionInvocationContext(_localctx)
          enterOuterAlt(_localctx, 2)
          this.state = 116
          function()
        }
        3 -> {
          _localctx = ThisInvocationContext(_localctx)
          enterOuterAlt(_localctx, 3)
          this.state = 117
          match(Tokens.T__34)
        }
        4 -> {
          _localctx = IndexInvocationContext(_localctx)
          enterOuterAlt(_localctx, 4)
          this.state = 118
          match(Tokens.T__35)
        }
        5 -> {
          _localctx = TotalInvocationContext(_localctx)
          enterOuterAlt(_localctx, 5)
          this.state = 119
          match(Tokens.T__36)
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class FunctionContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Function

    public fun sortArgument(): List<SortArgumentContext> =
      getRuleContexts(SortArgumentContext::class)

    public fun sortArgument(i: Int): SortArgumentContext? =
      getRuleContext(SortArgumentContext::class, i)

    public fun identifier(): IdentifierContext? = getRuleContext(IdentifierContext::class, 0)

    public fun paramList(): ParamListContext? = getRuleContext(ParamListContext::class, 0)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterFunction(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitFunction(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitFunction(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun function(): FunctionContext {
    var _localctx = FunctionContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 12, Rules.Function)
    var _la: Int

    try {
      this.state = 142
      errorHandler.sync(this)

      when (interpreter.adaptivePredict(_input, 10, context)) {
        1 -> {
          enterOuterAlt(_localctx, 1)
          this.state = 122
          match(Tokens.T__37)

          this.state = 123
          match(Tokens.T__27)

          this.state = 132
          errorHandler.sync(this)
          _la = _input.LA(1)

          if (
            ((((_la - 4)) and 0x3f.inv()) == 0 &&
              ((1L shl (_la - 4)) and -36028556684557949L) != 0L)
          ) {
            this.state = 124
            sortArgument()

            this.state = 129
            errorHandler.sync(this)
            _la = _input.LA(1)

            while (_la == Tokens.T__38) {
              this.state = 125
              match(Tokens.T__38)

              this.state = 126
              sortArgument()

              this.state = 131
              errorHandler.sync(this)
              _la = _input.LA(1)
            }
          }
          this.state = 134
          match(Tokens.T__28)
        }
        2 -> {
          enterOuterAlt(_localctx, 2)
          this.state = 135
          identifier()

          this.state = 136
          match(Tokens.T__27)

          this.state = 138
          errorHandler.sync(this)
          _la = _input.LA(1)

          if (
            ((((_la - 4)) and 0x3f.inv()) == 0 &&
              ((1L shl (_la - 4)) and -36028556684557949L) != 0L)
          ) {
            this.state = 137
            paramList()
          }
          this.state = 140
          match(Tokens.T__28)
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class SortArgumentContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.SortArgument

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    public constructor() : super()

    public fun copyFrom(ctx: SortArgumentContext) {
      super.copyFrom(ctx)
    }
  }

  public open class SortDirectionArgumentContext : SortArgumentContext {
    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public constructor(ctx: SortArgumentContext) {
      copyFrom(ctx)
    }

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterSortDirectionArgument(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitSortDirectionArgument(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitSortDirectionArgument(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun sortArgument(): SortArgumentContext {
    var _localctx = SortArgumentContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 14, Rules.SortArgument)
    var _la: Int

    try {
      _localctx = SortDirectionArgumentContext(_localctx)
      enterOuterAlt(_localctx, 1)
      this.state = 144
      expression(0)

      this.state = 146
      errorHandler.sync(this)
      _la = _input.LA(1)

      if (_la == Tokens.T__39 || _la == Tokens.T__40) {
        this.state = 145
        _la = _input.LA(1)

        if (!(_la == Tokens.T__39 || _la == Tokens.T__40)) {
          errorHandler.recoverInline(this)
        } else {
          if (_input.LA(1) == Tokens.EOF) {
            isMatchedEOF = true
          }

          errorHandler.reportMatch(this)
          consume()
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class ParamListContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.ParamList

    public fun expression(): List<ExpressionContext> = getRuleContexts(ExpressionContext::class)

    public fun expression(i: Int): ExpressionContext? = getRuleContext(ExpressionContext::class, i)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterParamList(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitParamList(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitParamList(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun paramList(): ParamListContext {
    var _localctx = ParamListContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 16, Rules.ParamList)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 148
      expression(0)

      this.state = 153
      errorHandler.sync(this)
      _la = _input.LA(1)

      while (_la == Tokens.T__38) {
        this.state = 149
        match(Tokens.T__38)

        this.state = 150
        expression(0)

        this.state = 155
        errorHandler.sync(this)
        _la = _input.LA(1)
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class InstanceSelectorContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.InstanceSelector

    public fun qualifiedIdentifier(): QualifiedIdentifierContext =
      getRuleContext(QualifiedIdentifierContext::class, 0)!!

    public fun instanceElementSelector(): List<InstanceElementSelectorContext> =
      getRuleContexts(InstanceElementSelectorContext::class)

    public fun instanceElementSelector(i: Int): InstanceElementSelectorContext? =
      getRuleContext(InstanceElementSelectorContext::class, i)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInstanceSelector(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInstanceSelector(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInstanceSelector(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun instanceSelector(): InstanceSelectorContext {
    var _localctx = InstanceSelectorContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 18, Rules.InstanceSelector)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 156
      qualifiedIdentifier()

      this.state = 157
      match(Tokens.T__29)

      this.state = 167
      errorHandler.sync(this)

      when (_input.LA(1)) {
        Tokens.T__41 -> /*LL1AltBlock*/ {
          this.state = 158
          match(Tokens.T__41)
        }
        Tokens.T__10,
        Tokens.T__11,
        Tokens.T__21,
        Tokens.T__22,
        Tokens.T__37,
        Tokens.T__39,
        Tokens.T__40,
        Tokens.IDENTIFIER,
        Tokens.DELIMITEDIDENTIFIER -> /*LL1AltBlock*/ {
          this.state = 159
          instanceElementSelector()

          this.state = 164
          errorHandler.sync(this)
          _la = _input.LA(1)

          while (_la == Tokens.T__38) {
            this.state = 160
            match(Tokens.T__38)

            this.state = 161
            instanceElementSelector()

            this.state = 166
            errorHandler.sync(this)
            _la = _input.LA(1)
          }
        }
        else -> throw NoViableAltException(this)
      }
      this.state = 169
      match(Tokens.T__30)
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class InstanceElementSelectorContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.InstanceElementSelector

    public fun identifier(): IdentifierContext = getRuleContext(IdentifierContext::class, 0)!!

    public fun expression(): ExpressionContext = getRuleContext(ExpressionContext::class, 0)!!

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterInstanceElementSelector(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitInstanceElementSelector(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitInstanceElementSelector(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun instanceElementSelector(): InstanceElementSelectorContext {
    var _localctx = InstanceElementSelectorContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 20, Rules.InstanceElementSelector)

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 171
      identifier()

      this.state = 172
      match(Tokens.T__41)

      this.state = 173
      expression(0)
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class QuantityContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Quantity

    public fun INTEGER(): TerminalNode? = getToken(Tokens.INTEGER, 0)

    public fun DECIMAL(): TerminalNode? = getToken(Tokens.DECIMAL, 0)

    public fun unit(): UnitContext? = getRuleContext(UnitContext::class, 0)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterQuantity(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitQuantity(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitQuantity(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun quantity(): QuantityContext {
    var _localctx = QuantityContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 22, Rules.Quantity)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 175
      _la = _input.LA(1)

      if (!(_la == Tokens.INTEGER || _la == Tokens.DECIMAL)) {
        errorHandler.recoverInline(this)
      } else {
        if (_input.LA(1) == Tokens.EOF) {
          isMatchedEOF = true
        }

        errorHandler.reportMatch(this)
        consume()
      }
      this.state = 177
      errorHandler.sync(this)

      when (interpreter.adaptivePredict(_input, 15, context)) {
        1 -> {
          this.state = 176
          unit()
        }
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class UnitContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Unit

    public fun dateTimePrecision(): DateTimePrecisionContext? =
      getRuleContext(DateTimePrecisionContext::class, 0)

    public fun pluralDateTimePrecision(): PluralDateTimePrecisionContext? =
      getRuleContext(PluralDateTimePrecisionContext::class, 0)

    public fun STRING(): TerminalNode? = getToken(Tokens.STRING, 0)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterUnit(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitUnit(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitUnit(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun unit(): UnitContext {
    var _localctx = UnitContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 24, Rules.Unit)

    try {
      this.state = 182
      errorHandler.sync(this)

      when (_input.LA(1)) {
        Tokens.T__42,
        Tokens.T__43,
        Tokens.T__44,
        Tokens.T__45,
        Tokens.T__46,
        Tokens.T__47,
        Tokens.T__48,
        Tokens.T__49 -> /*LL1AltBlock*/ {
          enterOuterAlt(_localctx, 1)
          this.state = 179
          dateTimePrecision()
        }
        Tokens.T__50,
        Tokens.T__51,
        Tokens.T__52,
        Tokens.T__53,
        Tokens.T__54,
        Tokens.T__55,
        Tokens.T__56,
        Tokens.T__57 -> /*LL1AltBlock*/ {
          enterOuterAlt(_localctx, 2)
          this.state = 180
          pluralDateTimePrecision()
        }
        Tokens.STRING -> /*LL1AltBlock*/ {
          enterOuterAlt(_localctx, 3)
          this.state = 181
          match(Tokens.STRING)
        }
        else -> throw NoViableAltException(this)
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class DateTimePrecisionContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.DateTimePrecision

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterDateTimePrecision(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitDateTimePrecision(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitDateTimePrecision(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun dateTimePrecision(): DateTimePrecisionContext {
    var _localctx = DateTimePrecisionContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 26, Rules.DateTimePrecision)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 184
      _la = _input.LA(1)

      if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 2243003720663040L) != 0L))) {
        errorHandler.recoverInline(this)
      } else {
        if (_input.LA(1) == Tokens.EOF) {
          isMatchedEOF = true
        }

        errorHandler.reportMatch(this)
        consume()
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class PluralDateTimePrecisionContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.PluralDateTimePrecision

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterPluralDateTimePrecision(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitPluralDateTimePrecision(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitPluralDateTimePrecision(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun pluralDateTimePrecision(): PluralDateTimePrecisionContext {
    var _localctx = PluralDateTimePrecisionContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 28, Rules.PluralDateTimePrecision)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 186
      _la = _input.LA(1)

      if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and 574208952489738240L) != 0L))) {
        errorHandler.recoverInline(this)
      } else {
        if (_input.LA(1) == Tokens.EOF) {
          isMatchedEOF = true
        }

        errorHandler.reportMatch(this)
        consume()
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class TypeSpecifierContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.TypeSpecifier

    public fun qualifiedIdentifier(): QualifiedIdentifierContext =
      getRuleContext(QualifiedIdentifierContext::class, 0)!!

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterTypeSpecifier(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitTypeSpecifier(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitTypeSpecifier(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun typeSpecifier(): TypeSpecifierContext {
    var _localctx = TypeSpecifierContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 30, Rules.TypeSpecifier)

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 188
      qualifiedIdentifier()
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class QualifiedIdentifierContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.QualifiedIdentifier

    public fun identifier(): List<IdentifierContext> = getRuleContexts(IdentifierContext::class)

    public fun identifier(i: Int): IdentifierContext? = getRuleContext(IdentifierContext::class, i)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterQualifiedIdentifier(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitQualifiedIdentifier(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitQualifiedIdentifier(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun qualifiedIdentifier(): QualifiedIdentifierContext {
    var _localctx = QualifiedIdentifierContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 32, Rules.QualifiedIdentifier)

    try {
      var _alt: Int
      enterOuterAlt(_localctx, 1)
      this.state = 190
      identifier()

      this.state = 195
      errorHandler.sync(this)
      _alt = interpreter.adaptivePredict(_input, 17, context)

      while (_alt != 2 && _alt != INVALID_ALT_NUMBER) {
        if (_alt == 1) {
          this.state = 191
          match(Tokens.T__0)

          this.state = 192
          identifier()
        }

        this.state = 197
        errorHandler.sync(this)
        _alt = interpreter.adaptivePredict(_input, 17, context)
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  public open class IdentifierContext : ParserRuleContext {
    override val ruleIndex: Int = Rules.Identifier

    public fun IDENTIFIER(): TerminalNode? = getToken(Tokens.IDENTIFIER, 0)

    public fun DELIMITEDIDENTIFIER(): TerminalNode? = getToken(Tokens.DELIMITEDIDENTIFIER, 0)

    public constructor(
      parent: ParserRuleContext?,
      invokingState: Int,
    ) : super(parent, invokingState) {}

    override fun enterRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.enterIdentifier(this)
      }
    }

    override fun exitRule(listener: ParseTreeListener) {
      if (listener is fhirpathListener) {
        listener.exitIdentifier(this)
      }
    }

    override fun <T> accept(visitor: ParseTreeVisitor<out T>): T {
      return if (visitor is fhirpathVisitor) {
        visitor.visitIdentifier(this)
      } else {
        visitor.visitChildren(this)
      }
    }
  }

  public fun identifier(): IdentifierContext {
    var _localctx = IdentifierContext(context, state)
    var _token: Token?
    var _ctx: RuleContext?

    enterRule(_localctx, 34, Rules.Identifier)
    var _la: Int

    try {
      enterOuterAlt(_localctx, 1)
      this.state = 198
      _la = _input.LA(1)

      if (!((((_la) and 0x3f.inv()) == 0 && ((1L shl _la) and -4611682445002008576L) != 0L))) {
        errorHandler.recoverInline(this)
      } else {
        if (_input.LA(1) == Tokens.EOF) {
          isMatchedEOF = true
        }

        errorHandler.reportMatch(this)
        consume()
      }
    } catch (re: RecognitionException) {
      _localctx.exception = re
      errorHandler.reportError(this, re)
      errorHandler.recover(this, re)
    } finally {
      exitRule()
    }

    return _localctx
  }

  override fun sempred(_localctx: RuleContext?, ruleIndex: Int, predIndex: Int): Boolean {
    when (ruleIndex) {
      1 -> return expression_sempred(_localctx as ExpressionContext?, predIndex)
    }

    return true
  }

  @Suppress("UNSAFE_CALL")
  private fun expression_sempred(_localctx: ExpressionContext?, predIndex: Int): Boolean {
    when (predIndex) {
      0 -> return (precpred(context!!, 10))
      1 -> return (precpred(context!!, 9))
      2 -> return (precpred(context!!, 7))
      3 -> return (precpred(context!!, 6))
      4 -> return (precpred(context!!, 5))
      5 -> return (precpred(context!!, 4))
      6 -> return (precpred(context!!, 3))
      7 -> return (precpred(context!!, 2))
      8 -> return (precpred(context!!, 1))
      9 -> return (precpred(context!!, 13))
      10 -> return (precpred(context!!, 12))
      11 -> return (precpred(context!!, 8))
    }

    return true
  }
}
