package com.applicationdesk.application.port.in;

import com.applicationdesk.domain.model.UserDocument;
import java.util.List;

/** F-STORE-01: the browser app's document storage when the service serves the app (see {@code service-bridge.js}). */
public interface UserDocumentsUseCase {

    List<UserDocument> list();

    UserDocument put(String id, String json);

    void delete(String id);
}
