@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-lume.ps1" -DbMode mysql
