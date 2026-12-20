package com.siberika.idea.pascal.util;

import com.intellij.concurrency.JobLauncher;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.util.Processor;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Cross-version bridge for {@link JobLauncher#getInstance() JobLauncher.getInstance()}:
 * <ul>
 *   <li>261+ expose {@code invokeConcurrentlyUnderContextProgress(List, Processor)}</li>
 *   <li>&le;260 expose {@code invokeConcurrentlyUnderProgress(List, ProgressIndicator, Processor)}</li>
 * </ul>
 * and no single signature is present in both eras, so a direct compile-time reference breaks
 * one side or the other (plugin verifier: "Invocation of unresolved method" / NoSuchMethodError).
 * Dispatch is resolved once reflectively, with a sequential fallback if neither is found.
 */
public final class JobLauncherUtil {

    private static final Method CONTEXT_PROGRESS_METHOD = findMethod("invokeConcurrentlyUnderContextProgress");
    private static final Method UNDER_PROGRESS_METHOD = findMethod("invokeConcurrentlyUnderProgress");

    private JobLauncherUtil() {
    }

    @Nullable
    private static Method findMethod(String name) {
        for (Method method : JobLauncher.class.getMethods()) {
            if (method.getName().equals(name)) {
                return method;
            }
        }
        return null;
    }

    public static <T> boolean runAll(List<? extends T> items, Processor<? super T> processor) {
        final JobLauncher launcher = JobLauncher.getInstance();
        try {
            if (CONTEXT_PROGRESS_METHOD != null) {
                return (boolean) CONTEXT_PROGRESS_METHOD.invoke(launcher, items, processor);
            }
            if (UNDER_PROGRESS_METHOD != null) {
                final ProgressIndicator indicator = ProgressManager.getInstance().getProgressIndicator();
                return (boolean) UNDER_PROGRESS_METHOD.invoke(launcher, items, indicator, processor);
            }
        }
        catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new RuntimeException(cause);
        }
        catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        // neither variant present: degrade to sequential processing
        for (T item : items) {
            if (!processor.process(item)) {
                return false;
            }
        }
        return true;
    }

}