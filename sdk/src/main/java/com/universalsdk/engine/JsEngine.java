package com.universalsdk.engine;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import java.util.Map;

public class JsEngine {

    public static String execute(String jsCode, String paramsJson, Map<String, Object> bridges) throws Exception {
        Context cx = Context.enter();
        try {
            // Required for Android ART/Dalvik stability
            cx.setOptimizationLevel(-1);
            cx.setLanguageVersion(Context.VERSION_ES6);

            Scriptable scope = cx.initStandardObjects();

            if (bridges != null) {
                for (Map.Entry<String, Object> entry : bridges.entrySet()) {
                    Object wrapped = Context.javaToJS(entry.getValue(), scope);
                    ScriptableObject.putProperty(scope, entry.getKey(), wrapped);
                }
            }

            ScriptableObject.putProperty(scope, "__PARAMS_RAW__", paramsJson != null ? paramsJson : "{}");

            String runner =
                    "var params = {};\n" +
                    "try { params = JSON.parse(__PARAMS_RAW__); } catch(e) { params = {}; }\n" +
                    jsCode + "\n" +
                    "(function() {\n" +
                    "  var out = (typeof main === 'function') ? main(params) : {};\n" +
                    "  if (out === undefined || out === null) return '{}';\n" +
                    "  if (typeof out === 'object') return JSON.stringify(out);\n" +
                    "  return JSON.stringify({ value: out });\n" +
                    "})();";

            Object result = cx.evaluateString(scope, runner, "UniversalSDK_RemoteJS", 1, null);
            return Context.toString(result);
        } finally {
            Context.exit();
        }
    }
}
