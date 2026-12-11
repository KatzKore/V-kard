#!/usr/bin/env node
"use strict";

const { spawnSync } = require("child_process");
const fs = require("fs");
const path = require("path");

const ROOT_DIR = __dirname;
const IS_WIN = process.platform === "win32";
const GRADLEW = path.join(ROOT_DIR, IS_WIN ? "gradlew.bat" : "gradlew");

function parseArgs(argv) {
  const args = new Set(argv.slice(2));
  if (args.has("--help") || args.has("-h")) {
    console.log(
      [
        "V-Kard APK / AAB Build Script",
        "",
        "Usage:",
        "  node buildapk.js            Build debug + release APKs",
        "  node buildapk.js --debug    Build debug APK only",
        "  node buildapk.js --release  Build release APK only",
        "  node buildapk.js --aab      Build release APK + Play Store AAB",
        "  node buildapk.js --test     Run JVM unit tests before building",
        "  node buildapk.js --all      Run unit tests + debug APK + release APK + AAB",
        "  node buildapk.js --offline  Pass --offline to Gradle",
      ].join("\n")
    );
    process.exit(0);
  }

  const runAll = args.has("--all");
  const wantDebug = runAll || args.has("--debug") || (!args.has("--release") && !args.has("--aab"));
  const wantRelease = runAll || args.has("--release") || args.has("--aab") || !args.has("--debug");
  const wantAab = runAll || args.has("--aab");
  const wantTest = runAll || args.has("--test");
  const offline = args.has("--offline");

  const tasks = [];
  if (wantTest) tasks.push("testDebugUnitTest");
  if (wantDebug) tasks.push("assembleDebug");
  if (wantRelease) tasks.push("assembleRelease");
  if (wantAab) tasks.push("bundleRelease");

  return { tasks, offline };
}

function resolveJavaHome(env) {
  if (IS_WIN) {
    const studioJbr = "C:\\Program Files\\Android\\Android Studio\\jbr";
    if (fs.existsSync(studioJbr)) {
      return studioJbr;
    }
  }
  if (env.JAVA_HOME && fs.existsSync(env.JAVA_HOME)) {
    return env.JAVA_HOME;
  }
  return null;
}

function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(2)} MB`;
  return `${(bytes / 1024).toFixed(1)} KB`;
}

function printArtifacts() {
  const candidates = [
    path.join(ROOT_DIR, "app", "build", "outputs", "apk", "debug", "app-debug.apk"),
    path.join(ROOT_DIR, "app", "build", "outputs", "apk", "release", "app-release.apk"),
    path.join(ROOT_DIR, "app", "build", "outputs", "bundle", "release", "app-release.aab"),
  ];

  console.log("\nBuild outputs:");
  let foundAny = false;
  for (const filePath of candidates) {
    if (fs.existsSync(filePath)) {
      const stat = fs.statSync(filePath);
      console.log(`  - ${path.relative(ROOT_DIR, filePath)} (${formatBytes(stat.size)})`);
      foundAny = true;
    }
  }
  if (!foundAny) {
    console.log("  (no APK/AAB outputs found)");
  }
}

function main() {
  if (!fs.existsSync(GRADLEW)) {
    console.error(`Error: Gradle wrapper not found at ${GRADLEW}`);
    process.exit(1);
  }

  const { tasks, offline } = parseArgs(process.argv);
  const gradleArgs = [...tasks, "--no-daemon"];
  if (offline) {
    gradleArgs.push("--offline");
  }

  const env = { ...process.env };
  const javaHome = resolveJavaHome(env);
  if (javaHome) {
    env.JAVA_HOME = javaHome;
    env.PATH = `${path.join(javaHome, "bin")}${path.delimiter}${env.PATH || ""}`;
  }

  console.log(`Running: ${path.basename(GRADLEW)} ${gradleArgs.join(" ")}`);
  if (env.JAVA_HOME) {
    console.log(`JAVA_HOME: ${env.JAVA_HOME}`);
  }

  const result = spawnSync(GRADLEW, gradleArgs, {
    cwd: ROOT_DIR,
    env,
    stdio: "inherit",
    shell: IS_WIN,
  });

  if (result.error) {
    console.error(`Failed to launch Gradle: ${result.error.message}`);
    process.exit(1);
  }

  if (result.status !== 0) {
    process.exit(result.status || 1);
  }

  printArtifacts();
}

main();
