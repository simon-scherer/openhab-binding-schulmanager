package org.openhab.core.storage;
public interface StorageService { <T> Storage<T> getStorage(String n); <T> Storage<T> getStorage(String n, ClassLoader c); }
