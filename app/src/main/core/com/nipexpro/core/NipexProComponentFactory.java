package com.nipexpro.core;

import android.app.Activity;
import android.app.AppComponentFactory;
import android.app.Application;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Process;
import dalvik.system.InMemoryDexClassLoader;
import java.io.File;

/**
 * NIPEX PRO AppComponentFactory loaded on API 28+.
 * On API 29+, instantiateClassLoader() decrypts protected payloads in memory
 * before any Application, ContentProvider, or Activity is loaded.
 */
public final class NipexProComponentFactory extends AppComponentFactory {

    @Override
    public ClassLoader instantiateClassLoader(ClassLoader cl, ApplicationInfo aInfo) {
        if (aInfo == null || aInfo.sourceDir == null || aInfo.packageName == null) {
            return super.instantiateClassLoader(cl, aInfo);
        }
        if (!NipexProCoreLoader.isInitialized()) {
            NipexProCoreLoader.DecryptedBundle bundle = NipexProCoreLoader.decryptAll(
                aInfo.sourceDir,
                aInfo.packageName,
                aInfo.dataDir
            );
            String librarySearchPath = buildLibrarySearchPath(aInfo);
            ClassLoader bootParent = (cl != null && cl.getParent() != null) ? cl.getParent() : cl;
            ClassLoader resourceBridge = (cl != null && bootParent != cl)
                ? new NipexProHostClassLoader.ResourceBridgeClassLoader(bootParent, cl)
                : bootParent;
            ClassLoader memLoader = new InMemoryDexClassLoader(
                bundle.dexBuffers,
                librarySearchPath,
                resourceBridge
            );
            NipexProCoreLoader.wipeBuffers(bundle.dexBuffers);
            ClassLoader hostShell = new NipexProHostClassLoader(librarySearchPath, cl, memLoader);

            AppComponentFactory origFactory = null;
            if (!bundle.metadata.originalFactoryClass.isEmpty()
                && !NipexProComponentFactory.class.getName().equals(bundle.metadata.originalFactoryClass)) {
                try {
                    origFactory = (AppComponentFactory) hostShell
                        .loadClass(bundle.metadata.originalFactoryClass)
                        .getDeclaredConstructor()
                        .newInstance();
                } catch (Throwable ignored) {
                }
            }
            ClassLoader finalLoader = hostShell;
            if (origFactory != null && Build.VERSION.SDK_INT >= 29) {
                try {
                    ClassLoader delegated = origFactory.instantiateClassLoader(hostShell, aInfo);
                    if (delegated != null) {
                        finalLoader = delegated;
                    }
                } catch (Throwable ignored) {
                }
            }
            NipexProCoreLoader.markInitialized(aInfo.packageName, bundle.metadata, finalLoader, origFactory);
            NipexProCoreLoader.startCoreWatchdog(
                aInfo.sourceDir,
                aInfo.dataDir,
                aInfo.packageName,
                bundle.metadata.antiDumpEnabled,
                bundle.metadata.antiTamperingEnabled
            );
            Thread.currentThread().setContextClassLoader(finalLoader);
            return finalLoader;
        }
        if (NipexProCoreLoader.isInitializedFor(aInfo.packageName)) {
            ClassLoader cached = NipexProCoreLoader.getActiveClassLoader();
            if (cached != null) {
                Thread.currentThread().setContextClassLoader(cached);
                return cached;
            }
        }
        return super.instantiateClassLoader(cl, aInfo);
    }

    private static String buildLibrarySearchPath(ApplicationInfo aInfo) {
        StringBuilder sb = new StringBuilder();
        if (aInfo.nativeLibraryDir != null && !aInfo.nativeLibraryDir.isEmpty()) {
            sb.append(aInfo.nativeLibraryDir);
        }
        final String[] abis = Process.is64Bit()
            ? Build.SUPPORTED_64_BIT_ABIS
            : Build.SUPPORTED_32_BIT_ABIS;
        if (aInfo.sourceDir != null && !aInfo.sourceDir.isEmpty()) {
            for (String abi : abis) {
                if (sb.length() > 0) sb.append(File.pathSeparatorChar);
                sb.append(aInfo.sourceDir).append("!/lib/").append(abi);
            }
        }
        if (aInfo.splitSourceDirs != null) {
            for (String splitDir : aInfo.splitSourceDirs) {
                if (splitDir != null && !splitDir.isEmpty()) {
                    for (String abi : abis) {
                        if (sb.length() > 0) sb.append(File.pathSeparatorChar);
                        sb.append(splitDir).append("!/lib/").append(abi);
                    }
                }
            }
        }
        if (aInfo.sharedLibraryFiles != null) {
            for (String sharedLib : aInfo.sharedLibraryFiles) {
                if (sharedLib != null && !sharedLib.isEmpty()) {
                    for (String abi : abis) {
                        if (sb.length() > 0) sb.append(File.pathSeparatorChar);
                        sb.append(sharedLib).append("!/lib/").append(abi);
                    }
                }
            }
        }
        return sb.toString();
    }

    @Override
    public Application instantiateApplication(ClassLoader cl, String className)
        throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        ClassLoader loader = activeLoader(cl);
        String targetClass = className;
        NipexProCoreLoader.CoreMetadata meta = NipexProCoreLoader.getCachedMetadata();
        if (meta != null && NipexProApplication.class.getName().equals(className)) {
            targetClass = meta.originalAppClass.isEmpty()
                ? NipexProApplication.class.getName()
                : meta.originalAppClass;
        }
        if (NipexProApplication.class.getName().equals(targetClass)) {
            return new NipexProApplication();
        }
        AppComponentFactory delegate = delegateFactory();
        if (delegate != null) {
            return delegate.instantiateApplication(loader, targetClass);
        }
        return super.instantiateApplication(loader, targetClass);
    }

    @Override
    public Activity instantiateActivity(ClassLoader cl, String className, Intent intent)
        throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        NipexProCoreLoader.assertGuardActiveIfRequired();
        ClassLoader loader = activeLoader(cl);
        AppComponentFactory delegate = delegateFactory();
        if (delegate != null) {
            return delegate.instantiateActivity(loader, className, intent);
        }
        return super.instantiateActivity(loader, className, intent);
    }

    @Override
    public BroadcastReceiver instantiateReceiver(ClassLoader cl, String className, Intent intent)
        throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        NipexProCoreLoader.assertGuardActiveIfRequired();
        ClassLoader loader = activeLoader(cl);
        AppComponentFactory delegate = delegateFactory();
        if (delegate != null) {
            return delegate.instantiateReceiver(loader, className, intent);
        }
        return super.instantiateReceiver(loader, className, intent);
    }

    @Override
    public Service instantiateService(ClassLoader cl, String className, Intent intent)
        throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        NipexProCoreLoader.assertGuardActiveIfRequired();
        ClassLoader loader = activeLoader(cl);
        AppComponentFactory delegate = delegateFactory();
        if (delegate != null) {
            return delegate.instantiateService(loader, className, intent);
        }
        return super.instantiateService(loader, className, intent);
    }

    @Override
    public ContentProvider instantiateProvider(ClassLoader cl, String className)
        throws InstantiationException, IllegalAccessException, ClassNotFoundException {
        if ("com.nipexpro.guard.NipexProGuardProvider".equals(className)) {
            NipexProCoreLoader.markGuardProviderInstantiated();
        }
        ClassLoader loader = activeLoader(cl);
        AppComponentFactory delegate = delegateFactory();
        if (delegate != null) {
            return delegate.instantiateProvider(loader, className);
        }
        return super.instantiateProvider(loader, className);
    }

    private static AppComponentFactory delegateFactory() {
        Object raw = NipexProCoreLoader.getDelegateFactory();
        return (raw instanceof AppComponentFactory) ? (AppComponentFactory) raw : null;
    }

    private static ClassLoader activeLoader(ClassLoader fallback) {
        ClassLoader active = NipexProCoreLoader.getActiveClassLoader();
        return active != null ? active : fallback;
    }
}
