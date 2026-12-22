import io
import numpy as np
from PIL import Image


def analyze_plant_image(image_bytes, ref_object_size_cm2=1.0, ref_pixel_count=None):
    """
    Analyzes a leaf image byte array using NumPy and PIL.

    Parameters:
    - image_bytes: bytes or bytearray of the captured leaf image.
    - ref_object_size_cm2: Area of the reference object in square centimeters (default: 1.0 cm²).
    - ref_pixel_count: (Optional) Total pixel count of the reference object. If not provided,
                       a standard estimation relative to image dimension or direct ratio is used.

    Returns:
    - dict with keys:
        'total_leaf_area_cm2': float
        'damage_percentage': float
        'healthy_percentage': float
        'total_leaf_pixels': int
        'healthy_pixels': int
        'damaged_pixels': int
    """
    # Load image from bytes
    img = Image.open(io.BytesIO(bytes(image_bytes))).convert("RGB")
    img_np = np.array(img)

    # Convert image to HSV for color segmentation
    hsv_img = Image.fromarray(img_np).convert("HSV")
    hsv_np = np.array(hsv_img)

    h = hsv_np[:, :, 0]  # Hue (0-255 in PIL: 0° - 360°)
    s = hsv_np[:, :, 1]  # Saturation (0-255)
    v = hsv_np[:, :, 2]  # Value/Brightness (0-255)

    # 1. Healthy green leaf mask
    # Green hue in PIL HSV is roughly 25 to 90 (approx 35° to 127°)
    green_mask = (h >= 25) & (h <= 95) & (s >= 30) & (v >= 30)

    # 2. Damaged leaf mask (yellow, brown, rust, dark spots on leaf)
    # Yellow/Brown hue in PIL HSV: Hue roughly 5 to 24 (approx 7° to 34°), or low saturation/value brown
    yellow_brown_mask = ((h >= 5) & (h < 25) & (s >= 20) & (v >= 20)) | \
                        ((h >= 0) & (h < 5) & (s >= 30) & (v >= 20) & (v <= 180))  # Dark brown / rust

    # Combine masks to find total leaf pixels
    healthy_pixels = int(np.sum(green_mask))
    damaged_pixels = int(np.sum(yellow_brown_mask))
    total_leaf_pixels = healthy_pixels + damaged_pixels

    if total_leaf_pixels == 0:
        return {
            "total_leaf_area_cm2": 0.0,
            "damage_percentage": 0.0,
            "healthy_percentage": 0.0,
            "total_leaf_pixels": 0,
            "healthy_pixels": 0,
            "damaged_pixels": 0
        }

    # Calculate damage percentage
    damage_percentage = (damaged_pixels / total_leaf_pixels) * 100.0
    healthy_percentage = (healthy_pixels / total_leaf_pixels) * 100.0

    # Calculate leaf area based on reference object size
    # If reference pixel count is provided, use exact ratio: cm² per pixel = ref_object_size_cm2 / ref_pixel_count
    # Otherwise, calculate scaling factor based on ref_object_size_cm2 as unit area ratio per 1000 pixels or standard scale
    if ref_pixel_count is not None and ref_pixel_count > 0:
        cm2_per_pixel = float(ref_object_size_cm2) / float(ref_pixel_count)
    else:
        # Default pixel ratio assumption if reference pixel count isn't specified
        # (e.g. ref_object_size_cm2 represents the calibration factor or area multiplier)
        total_img_pixels = img_np.shape[0] * img_np.shape[1]
        # Estimating pixel density ratio normalized to 100,000 pixels for 1 cm²
        cm2_per_pixel = (float(ref_object_size_cm2) / 10000.0)

    total_leaf_area_cm2 = total_leaf_pixels * cm2_per_pixel

    return {
        "total_leaf_area_cm2": round(float(total_leaf_area_cm2), 2),
        "damage_percentage": round(float(damage_percentage), 2),
        "healthy_percentage": round(float(healthy_percentage), 2),
        "total_leaf_pixels": healthy_pixels,
        "healthy_pixels": healthy_pixels,
        "damaged_pixels": damaged_pixels
    }
