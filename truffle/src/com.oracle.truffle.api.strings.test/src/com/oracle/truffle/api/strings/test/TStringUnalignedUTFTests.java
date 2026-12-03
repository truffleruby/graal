/*
 * Copyright (c) 2026, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * The Universal Permissive License (UPL), Version 1.0
 *
 * Subject to the condition set forth below, permission is hereby granted to any
 * person obtaining a copy of this software, associated documentation and/or
 * data (collectively the "Software"), free of charge and under any and all
 * copyright rights in the Software, and any and all patent rights owned or
 * freely licensable by each licensor hereunder covering either (i) the
 * unmodified Software as contributed to or provided by such licensor, or (ii)
 * the Larger Works (as defined below), to deal in both
 *
 * (a) the Software, and
 *
 * (b) any piece of software and/or hardware listed in the lrgrwrks.txt file if
 * one is included with the Software each a "Larger Work" to which the Software
 * is contributed by such licensors),
 *
 * without restriction, including without limitation the rights to copy, create
 * derivative works of, display, perform, and distribute the Software and make,
 * use, sell, offer for sale, import, export, have made, and have sold the
 * Software and the Larger Work(s), and to sublicense the foregoing rights on
 * either these or other terms.
 *
 * This license is subject to the following condition:
 *
 * The above copyright notice and either this complete permission notice or at a
 * minimum a reference to the UPL must be included in all copies or substantial
 * portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.oracle.truffle.api.strings.test;

import static com.oracle.truffle.api.strings.TruffleString.Encoding.BYTES;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_16BE;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_16BE_UNALIGNED;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_16LE;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_16LE_UNALIGNED;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_32BE;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_32BE_UNALIGNED;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_32LE;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_32LE_UNALIGNED;
import static com.oracle.truffle.api.strings.TruffleString.Encoding.UTF_8;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import org.junit.Assert;
import org.junit.Test;

import com.oracle.truffle.api.strings.MutableTruffleString;
import com.oracle.truffle.api.strings.TruffleString;
import com.oracle.truffle.api.strings.TruffleString.Encoding;
import com.oracle.truffle.api.strings.TruffleStringBuilder;

public class TStringUnalignedUTFTests extends TStringTestBase {

    private static final Encoding[] ALIGNED = {UTF_16LE, UTF_16BE, UTF_32LE, UTF_32BE};
    private static final Encoding[] UNALIGNED = {UTF_16LE_UNALIGNED, UTF_16BE_UNALIGNED, UTF_32LE_UNALIGNED, UTF_32BE_UNALIGNED};
    private static final Charset[] CHARSETS = {StandardCharsets.UTF_16LE, StandardCharsets.UTF_16BE, Charset.forName("UTF-32LE"), Charset.forName("UTF-32BE")};

    private static final String[] STRINGS = {"a", "abc", "abé", "ab€", "ab😀c"};

    private static int codeUnitSize(int i) {
        return i < 2 ? 2 : 4;
    }

    @Test
    public void testNamesStayMappedToAlignedVariants() {
        Assert.assertSame(UTF_16LE, Encoding.fromJCodingName("UTF-16LE"));
        Assert.assertSame(UTF_16BE, Encoding.fromJCodingName("UTF-16BE"));
        Assert.assertSame(UTF_32LE, Encoding.fromJCodingName("UTF-32LE"));
        Assert.assertSame(UTF_32BE, Encoding.fromJCodingName("UTF-32BE"));
    }

    @Test
    public void testValid() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            for (String s : STRINGS) {
                byte[] bytes = s.getBytes(CHARSETS[i]);
                TruffleString ts = TruffleString.fromByteArrayUncached(bytes, enc);
                Assert.assertEquals(bytes.length, ts.byteLength(enc));
                Assert.assertEquals(s.codePointCount(0, s.length()), ts.codePointLengthUncached(enc));
                Assert.assertEquals(TruffleString.CodeRange.VALID, ts.getCodeRangeUncached(enc));
                Assert.assertTrue(ts.isValidUncached(enc));
                Assert.assertEquals(0, ts.getStringCompactionLevelUncached(enc).getLog2());
                Assert.assertArrayEquals(bytes, ts.copyToByteArrayUncached(enc));
                Assert.assertEquals(s, ts.toJavaStringUncached());
                int[] codepoints = s.codePoints().toArray();
                for (int j = 0; j < codepoints.length; j++) {
                    Assert.assertEquals(codepoints[j], ts.codePointAtIndexUncached(j, enc));
                }
                Assert.assertEquals(s, ts.switchEncodingUncached(UTF_8).toJavaStringUncached());
                Assert.assertEquals(ts, TruffleString.fromJavaStringUncached(s, UTF_8).switchEncodingUncached(enc));
                Assert.assertEquals(ts, TruffleString.fromJavaStringUncached(s, enc));
            }
        }
    }

    @Test
    public void testOddByteLength() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            int unit = codeUnitSize(i);
            byte[] valid = "ab".getBytes(CHARSETS[i]);
            for (int extra = 1; extra < unit; extra++) {
                byte[] bytes = new byte[valid.length + extra];
                System.arraycopy(valid, 0, bytes, 0, valid.length);
                TruffleString ts = TruffleString.fromByteArrayUncached(bytes, enc);
                Assert.assertEquals(bytes.length, ts.byteLength(enc));
                Assert.assertEquals(3, ts.codePointLengthUncached(enc));
                Assert.assertEquals(TruffleString.CodeRange.BROKEN, ts.getCodeRangeUncached(enc));
                Assert.assertFalse(ts.isValidUncached(enc));
                Assert.assertArrayEquals(bytes, ts.copyToByteArrayUncached(enc));
                Assert.assertEquals('a', ts.codePointAtIndexUncached(0, enc));
                Assert.assertEquals('b', ts.codePointAtIndexUncached(1, enc));
                Assert.assertEquals("ab�", ts.toJavaStringUncached());
                for (boolean lazy : new boolean[]{true, false}) {
                    TruffleString last = ts.substringUncached(2, 1, enc, lazy);
                    Assert.assertEquals(extra, last.byteLength(enc));
                    Assert.assertFalse(last.isValidUncached(enc));
                    Assert.assertEquals(ts, ts.substringUncached(0, 2, enc, lazy).concatUncached(last, enc, false));
                    Assert.assertEquals(valid.length / 2 + extra, ts.substringUncached(1, 2, enc, lazy).byteLength(enc));
                }
                Assert.assertEquals(valid.length, ts.codePointIndexToByteIndexUncached(0, 2, enc));
                Assert.assertEquals(2, ts.byteIndexToCodePointIndexUncached(0, valid.length, enc));
                TruffleString aligned = ts.switchEncodingUncached(ALIGNED[i]);
                Assert.assertEquals(valid.length + unit, aligned.byteLength(ALIGNED[i]));
                Assert.assertEquals("ab�", aligned.toJavaStringUncached());
            }
        }
    }

    @Test
    public void testMisalignedByteIndices() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            byte[] bytes = "abc".getBytes(CHARSETS[i]);
            TruffleString ts = TruffleString.fromByteArrayUncached(bytes, enc);
            for (int from = 0; from <= bytes.length; from++) {
                for (int len = 0; len <= bytes.length - from; len++) {
                    byte[] expected = new byte[len];
                    System.arraycopy(bytes, from, expected, 0, len);
                    for (boolean lazy : new boolean[]{true, false}) {
                        TruffleString sub = ts.substringByteIndexUncached(from, len, enc, lazy);
                        Assert.assertEquals(len, sub.byteLength(enc));
                        Assert.assertArrayEquals(expected, sub.copyToByteArrayUncached(enc));
                        Assert.assertEquals(TruffleString.fromByteArrayUncached(expected, enc), sub);
                    }
                }
                if (from < bytes.length) {
                    Assert.assertEquals(Byte.toUnsignedInt(bytes[from]), ts.readByteUncached(from, enc));
                }
            }
        }
    }

    @Test
    public void testForceEncoding() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            Encoding aligned = ALIGNED[i];
            for (String s : STRINGS) {
                byte[] bytes = s.getBytes(CHARSETS[i]);
                TruffleString a = TruffleString.fromByteArrayUncached(bytes, aligned);
                TruffleString u = a.forceEncodingUncached(aligned, enc);
                Assert.assertEquals(bytes.length, u.byteLength(enc));
                Assert.assertArrayEquals(bytes, u.copyToByteArrayUncached(enc));
                Assert.assertEquals(a, u.forceEncodingUncached(enc, aligned));
                Assert.assertEquals(u, a.switchEncodingUncached(enc));
                Assert.assertEquals(a, u.switchEncodingUncached(aligned));
                Assert.assertEquals(u, TruffleString.fromByteArrayUncached(bytes, BYTES).forceEncodingUncached(BYTES, enc));
                Assert.assertArrayEquals(bytes, u.forceEncodingUncached(enc, BYTES).copyToByteArrayUncached(BYTES));
            }
            byte[] odd = {1, 2, 3, 4, 5};
            TruffleString u = TruffleString.fromByteArrayUncached(odd, BYTES).forceEncodingUncached(BYTES, enc);
            Assert.assertArrayEquals(odd, u.copyToByteArrayUncached(enc));
            Assert.assertThrows(IllegalArgumentException.class, () -> u.forceEncodingUncached(enc, aligned));
        }
    }

    @Test
    public void testNotCompatibleWithOtherEncodings() {
        TruffleString ascii = TruffleString.fromJavaStringUncached("abc", UTF_8);
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            Assert.assertFalse(ascii.isCompatibleToUncached(enc));
            TruffleString u = TruffleString.fromByteArrayUncached("abc".getBytes(CHARSETS[i]), enc);
            Assert.assertFalse(u.isCompatibleToUncached(ALIGNED[i]));
            Assert.assertFalse(u.isCompatibleToUncached(UTF_8));
            Assert.assertTrue(u.isCompatibleToUncached(enc));
        }
    }

    @Test
    public void testConcatAndBuilder() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            byte[] bytes = "ab".getBytes(CHARSETS[i]);
            TruffleString ts = TruffleString.fromByteArrayUncached(bytes, enc);
            TruffleString head = ts.substringByteIndexUncached(0, 1, enc, false);
            TruffleString tail = ts.substringByteIndexUncached(1, bytes.length - 1, enc, false);
            for (boolean lazy : new boolean[]{true, false}) {
                TruffleString concat = head.concatUncached(tail, enc, lazy);
                Assert.assertEquals(ts, concat);
                Assert.assertTrue(concat.isValidUncached(enc));
                Assert.assertEquals(2, concat.codePointLengthUncached(enc));
            }
            TruffleStringBuilder sb = TruffleStringBuilder.create(enc);
            sb.appendCodePointUncached('a');
            sb.appendCodePointUncached(0x1f600);
            sb.appendStringUncached(ts);
            Assert.assertEquals("a😀ab", sb.toStringUncached().toJavaStringUncached());
        }
    }

    @Test
    public void testConcatEmpty() {
        for (Encoding enc : UNALIGNED) {
            for (boolean lazy : new boolean[]{true, false}) {
                TruffleString a = UTF_8.getEmpty().concatUncached(enc.getEmpty(), UTF_8, lazy);
                Assert.assertTrue(a.isCompatibleToUncached(UTF_8));
                Assert.assertEquals(0, a.byteLength(UTF_8));
                TruffleString b = enc.getEmpty().concatUncached(UTF_8.getEmpty(), enc, lazy);
                Assert.assertTrue(b.isCompatibleToUncached(enc));
                Assert.assertEquals(0, b.byteLength(enc));
            }
        }
    }

    @Test
    public void testMutable() {
        for (int i = 0; i < UNALIGNED.length; i++) {
            Encoding enc = UNALIGNED[i];
            byte[] bytes = "ab".getBytes(CHARSETS[i]);
            MutableTruffleString ms = MutableTruffleString.fromByteArrayUncached(bytes.clone(), 0, bytes.length, enc, false);
            Assert.assertTrue(ms.isValidUncached(enc));
            for (int j = 0; j < bytes.length; j++) {
                ms.writeByteUncached(j, (byte) 0xdc, enc);
            }
            Assert.assertFalse(ms.isValidUncached(enc));
            Assert.assertEquals(0xdc, ms.readByteUncached(1, enc));
            MutableTruffleString odd = MutableTruffleString.fromByteArrayUncached(new byte[]{1, 2, 3}, 0, 3, enc, false);
            Assert.assertEquals(3, odd.byteLength(enc));
            Assert.assertEquals(3, odd.asTruffleStringUncached(enc).byteLength(enc));
        }
    }
}
