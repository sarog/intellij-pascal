package com.siberika.idea.pascal.module;

import com.intellij.openapi.components.Service;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Author: George Bakhtadze
 * Date: 03/05/2019
 */
@Service(Service.Level.PROJECT)
public final class PascalProjectService {

    public static final String KEY_PARSING = "parsing";

    private static final Map<String, Object> DATA = new ConcurrentHashMap<>();

    public static PascalProjectService getInstance(@NotNull Project project) {
        return project.getService(PascalProjectService.class);
    }

    public Object getData(String key) {
        return DATA.get(key);
    }

    public void setData(String key, Object value) {
        if (value != null) {
            DATA.put(key, value);
        }
    }

    public void remove(String key) {
        DATA.remove(key);
    }
}