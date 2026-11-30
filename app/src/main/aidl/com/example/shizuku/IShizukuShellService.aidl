package com.example.shizuku;

interface IShizukuShellService {
    void destroy() = 16777114;
    String runCommand(String command) = 2;
    int getUid() = 3;
}
