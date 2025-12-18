import onnx

model = onnx.load("best.onnx")

for opset in model.opset_import:
    if opset.domain == "" or opset.domain == "ai.onnx":
        opset.version = 17

onnx.save(model, "best_v17.onnx")
print("Model opset changed to 17")
