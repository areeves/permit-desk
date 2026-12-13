package io.github.areeves.permitdesk.storage;

import java.io.InputStream;
import org.springframework.core.io.Resource;

/** Where uploaded files live. Callers only ever hold the key that {@link #save} returns. */
public interface FileStorage {

    /** Stores the content and returns the key to find it again. */
    String save(InputStream content);

    /** The stored file. Check {@code exists()} on the result. */
    Resource open(String key);

    /** Removes the file. Does nothing if it is already gone. */
    void delete(String key);
}
