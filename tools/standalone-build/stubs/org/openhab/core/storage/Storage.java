package org.openhab.core.storage;
public interface Storage<T> { T put(String k, T v); T remove(String k); boolean containsKey(String k); T get(String k); }
