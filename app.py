from fastapi import FastAPI, UploadFile, File
from PIL import Image
import io
import torch
from transformers import pipeline

app = FastAPI(title="AniSnap Python AI Worker")

# Initialize Hugging Face pipeline for image description/feature analysis
# Uses a lightweight free Vision model
print("Loading Hugging Face model pipeline...")
captioner = pipeline("image-to-text", model="Salesforce/blip-image-captioning-base")

@app.post("/analyze-style")
async def analyze_style(file: UploadFile = File(...)):
    contents = await file.read()
    image = Image.open(io.BytesIO(contents)).convert("RGB")

    # Run Hugging Face vision inference
    results = captioner(image)
    style_description = results[0]["generated_text"]

    return {
        "status": "success",
        "style_description": f"Dominant aesthetic features: {style_description}"
    }

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=5000)