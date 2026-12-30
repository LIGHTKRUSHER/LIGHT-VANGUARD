// KernelSU / AxManager-compatible WebUI bridge (ES module).
// Loaded when a plugin page imports "kernelsu" or requests /internal/kernelsu.js.
let callbackCounter = 0;

function getUniqueCallbackName(prefix) {
  return `${prefix}_callback_${Date.now()}_${callbackCounter++}`;
}

export function exec(command, options) {
  if (typeof options === "undefined") {
    options = {};
  }
  return new Promise((resolve, reject) => {
    const callbackFuncName = getUniqueCallbackName("exec");
    window[callbackFuncName] = (errno, stdout, stderr) => {
      delete window[callbackFuncName];
      resolve({ errno, stdout, stderr });
    };
    try {
      ksu.exec(command, JSON.stringify(options), callbackFuncName);
    } catch (error) {
      delete window[callbackFuncName];
      reject(error);
    }
  });
}

function Stdio() {
  this.listeners = {};
}
Stdio.prototype.on = function (event, listener) {
  if (!this.listeners[event]) {
    this.listeners[event] = [];
  }
  this.listeners[event].push(listener);
};
Stdio.prototype.emit = function (event, ...args) {
  if (this.listeners[event]) {
    this.listeners[event].forEach((listener) => listener(...args));
  }
};

function ChildProcess() {
  this.listeners = {};
  this.stdin = new Stdio();
  this.stdout = new Stdio();
  this.stderr = new Stdio();
}
ChildProcess.prototype.on = function (event, listener) {
  if (!this.listeners[event]) {
    this.listeners[event] = [];
  }
  this.listeners[event].push(listener);
};
ChildProcess.prototype.emit = function (event, ...args) {
  if (this.listeners[event]) {
    this.listeners[event].forEach((listener) => listener(...args));
  }
  this.stdout.emit(event, ...args);
  this.stderr.emit(event, ...args);
};

export function spawn(command, args, options) {
  if (typeof args === "undefined") {
    args = [];
  } else if (!Array.isArray(args)) {
    options = args;
    args = [];
  }
  if (typeof options === "undefined") {
    options = {};
  }
  const child = new ChildProcess();
  const childCallbackName = getUniqueCallbackName("spawn");
  window[childCallbackName] = child;

  child.on("exit", () => {
    delete window[childCallbackName];
  });

  try {
    ksu.spawn(command, JSON.stringify(args), JSON.stringify(options), childCallbackName);
  } catch (error) {
    child.emit("error", error);
    delete window[childCallbackName];
  }
  return child;
}

export function fullScreen(isFullScreen) {
  ksu.fullScreen(isFullScreen);
}

export function enableEdgeToEdge(enable = true) {
  ksu.enableInsets(enable);
}

export function toast(message) {
  ksu.toast(message);
}

export function moduleInfo() {
  return ksu.moduleInfo();
}

export function listPackages(type) {
  try {
    return JSON.parse(ksu.listPackages(type));
  } catch (error) {
    return [];
  }
}

export function getPackagesInfo(packages) {
  try {
    if (typeof packages !== "string") {
      packages = JSON.stringify(packages);
    }
    return JSON.parse(ksu.getPackagesInfo(packages));
  } catch (error) {
    return [];
  }
}

export function getPackagesIcons(packages, size = 128) {
  try {
    if (typeof packages !== "string") {
      packages = JSON.stringify(packages);
    }
    return JSON.parse(ksu.getPackagesIcons(packages, size));
  } catch (error) {
    return [];
  }
}

export function exit() {
  ksu.exit();
}
