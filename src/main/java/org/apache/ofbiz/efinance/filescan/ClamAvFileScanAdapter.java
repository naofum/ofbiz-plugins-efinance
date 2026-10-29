/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.ofbiz.efinance.filescan;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.apache.ofbiz.base.util.Debug;
import org.apache.ofbiz.base.util.UtilProperties;

/**
 * Fail-closed ClamAV INSTREAM adapter. If the configured clamd endpoint is
 * unavailable, the upload remains pending for an operator instead of being
 * automatically approved.
 */
public class ClamAvFileScanAdapter implements FileScanAdapter {
    private static final String MODULE = ClamAvFileScanAdapter.class.getName();
    private static final String RESOURCE = "efinance";
    private static final int CHUNK_SIZE = 8192;

    @Override
    public FileScanResult scan(FileScanRequest request) {
        ByteBuffer content = request.getContent();
        if (content == null || !content.hasRemaining()) {
            return FileScanResult.pending("Empty file content");
        }
        String host = UtilProperties.getPropertyValue(RESOURCE,
                "efinance.filescan.clamav.host", "127.0.0.1");
        int port = UtilProperties.getPropertyAsInteger(RESOURCE,
                "efinance.filescan.clamav.port", 3310);
        int timeout = UtilProperties.getPropertyAsInteger(RESOURCE,
                "efinance.filescan.clamav.timeout.ms", 3000);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeout);
            socket.setSoTimeout(timeout);
            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            output.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            ByteBuffer copy = content.asReadOnlyBuffer();
            byte[] chunk = new byte[CHUNK_SIZE];
            while (copy.hasRemaining()) {
                int size = Math.min(copy.remaining(), CHUNK_SIZE);
                copy.get(chunk, 0, size);
                output.writeInt(size);
                output.write(chunk, 0, size);
            }
            output.writeInt(0);
            output.flush();

            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.US_ASCII));
            String response = reader.readLine();
            if (response == null || response.isBlank()) {
                return FileScanResult.pending("ClamAV returned an empty response");
            }
            if (response.contains("FOUND")) {
                return FileScanResult.infected(response, "CLAMAV");
            }
            if (response.endsWith("OK")) {
                return FileScanResult.ok("CLAMAV");
            }
            return FileScanResult.pending("ClamAV response: " + response);
        } catch (IOException e) {
            Debug.logWarning("ClamAV scan unavailable: " + e.getMessage(), MODULE);
            return FileScanResult.pending("ClamAV unavailable; upload requires review");
        }
    }
}
