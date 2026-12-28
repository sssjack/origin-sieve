// Generated from the synthetic manifests in examples/ using the packaged CLI.
const REPORT_EXAMPLES = {
  "drift": {
    "schemaVersion": 1,
    "engine": "spring-boot/4.2.1",
    "result": "RULE_FAILED",
    "rows": [
      {
        "key": "demo.batch-size",
        "status": "VALUE_AND_SOURCE_CHANGED",
        "valueChanged": true,
        "winnerChanged": true,
        "before": {
          "winner": {
            "source": "file:application-prod.properties",
            "line": 3,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 3,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "cli",
            "line": null,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application-prod.properties",
              "line": 3,
              "document": null
            },
            {
              "source": "file:application.properties",
              "line": 3,
              "document": null
            }
          ]
        },
        "rule": null
      },
      {
        "key": "demo.mode",
        "status": "SOURCE_CHANGED",
        "valueChanged": false,
        "winnerChanged": true,
        "before": {
          "winner": {
            "source": "file:application-prod.properties",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 2,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "env",
            "line": null,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application-prod.properties",
              "line": 2,
              "document": null
            },
            {
              "source": "file:application.properties",
              "line": 2,
              "document": null
            }
          ]
        },
        "rule": {
          "expected": "file:application-prod.properties",
          "actual": "env",
          "result": "FAIL"
        }
      },
      {
        "key": "demo.shared",
        "status": "UNCHANGED",
        "valueChanged": false,
        "winnerChanged": false,
        "before": {
          "winner": {
            "source": "file:overrides.yaml",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 4,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "file:overrides.yaml",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 4,
              "document": null
            }
          ]
        },
        "rule": null
      }
    ]
  },
  "after": {
    "schemaVersion": 1,
    "engine": "spring-boot/4.2.1",
    "result": "OK",
    "rows": [
      {
        "key": "demo.batch-size",
        "status": "VALUE_AND_SOURCE_CHANGED",
        "valueChanged": true,
        "winnerChanged": true,
        "before": {
          "winner": {
            "source": "file:application-prod.properties",
            "line": 3,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 3,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "cli",
            "line": null,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application-prod.properties",
              "line": 3,
              "document": null
            },
            {
              "source": "file:application.properties",
              "line": 3,
              "document": null
            }
          ]
        },
        "rule": null
      },
      {
        "key": "demo.mode",
        "status": "UNCHANGED",
        "valueChanged": false,
        "winnerChanged": false,
        "before": {
          "winner": {
            "source": "file:application-prod.properties",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 2,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "file:application-prod.properties",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 2,
              "document": null
            }
          ]
        },
        "rule": {
          "expected": "file:application-prod.properties",
          "actual": "file:application-prod.properties",
          "result": "PASS"
        }
      },
      {
        "key": "demo.shared",
        "status": "UNCHANGED",
        "valueChanged": false,
        "winnerChanged": false,
        "before": {
          "winner": {
            "source": "file:overrides.yaml",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 4,
              "document": null
            }
          ]
        },
        "after": {
          "winner": {
            "source": "file:overrides.yaml",
            "line": 2,
            "document": null
          },
          "shadowed": [
            {
              "source": "file:application.properties",
              "line": 4,
              "document": null
            }
          ]
        },
        "rule": null
      }
    ]
  },
  "missing": {
    "schemaVersion": 1,
    "engine": "spring-boot/4.2.1",
    "result": "UNKNOWN",
    "side": "after",
    "code": "MISSING_REQUIRED_FILE"
  }
};
