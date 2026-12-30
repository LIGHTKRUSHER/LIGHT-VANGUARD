// AxManager (Axeron API) compatible WebUI bridge (ES module).
let callbackCounter = 0;

export function exec(command, options) {
  if (typeof options === "undefined") {
    options = {};
  }
  return new Promise((resolve, reject) => {
    const name = `axeron_exec_callback_${Date.now()}_${callbackCounter++}`;
    window[name] = (errno, stdout, stderr) => {
      delete window[name];
      resolve({ errno, stdout, stderr });
    };
    try {
      Axeron.exec(command, JSON.stringify(options), name);
    } catch (error) {
      delete window[name];
      reject(error);
    }
  });
}

export function toast(message) {
  Axeron.toast(message);
}

export function moduleInfo() {
  try {
    return JSON.parse(Axeron.moduleInfo());
  } catch (error) {
    return {};
  }
}
