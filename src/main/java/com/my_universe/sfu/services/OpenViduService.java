package com.my_universe.sfu.services;

import io.openvidu.java.client.ConnectionProperties;
import io.openvidu.java.client.OpenViduHttpException;
import io.openvidu.java.client.OpenViduJavaClientException;

public interface OpenViduService {
    public String createSession() throws OpenViduJavaClientException, OpenViduHttpException;
    public String createConnection(String sessionId, ConnectionProperties connectionProperties)
            throws OpenViduJavaClientException, OpenViduHttpException;
    public String createConnection(String sessionId) throws OpenViduJavaClientException, OpenViduHttpException;
}
