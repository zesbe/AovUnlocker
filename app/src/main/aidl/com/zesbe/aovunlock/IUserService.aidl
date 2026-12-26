package com.zesbe.aovunlock;

interface IUserService {
    void destroy();
    String findLatestVersion(String basePath);
    String saveFile(String path, in byte[] content);
    String backupFile(String srcPath, String backupDir);
    byte[] readFile(String path);
}
