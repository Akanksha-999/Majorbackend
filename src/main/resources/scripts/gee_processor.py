import ee
import sys
import json
from datetime import datetime

def log_debug(msg):
    """Log debug messages to stderr"""
    print(f"[PY_DEBUG] {msg}", file=sys.stderr)

def main():
    try:
        # Read input from stdin
        raw_input = sys.stdin.read()
        log_debug(f"Raw input received: {raw_input}")
        
        # Parse JSON input
        args = json.loads(raw_input)
        log_debug(f"Parsed input: {args}")

        # Initialize Earth Engine
        log_debug("Initializing Earth Engine...")
        ee.Initialize(project='earth-engine-major')

        
        # Process AOI
        log_debug("Processing AOI...")
        aoi = ee.Geometry.Polygon(args['geometry']['coordinates'])
        
        # Fetch Sentinel-1
        log_debug("Fetching Sentinel-1...")
        s1_collection = (ee.ImageCollection('COPERNICUS/S1_GRD')
            .filterBounds(aoi)
            .filterDate(args['start_date'], args['end_date'])
            .filter(ee.Filter.listContains('transmitterReceiverPolarisation', 'VV')))
        
        s1_image = s1_collection.first()
        if not s1_image:
            raise Exception("No Sentinel-1 images found")
            
        s1_url = s1_image.getDownloadURL({'scale': 10, 'region': aoi})
        
        # Optional Sentinel-2
        s2_url = None
        if args.get('include_s2', False):
            log_debug("Fetching Sentinel-2...")
            s2_collection = (ee.ImageCollection('COPERNICUS/S2_SR')
                .filterBounds(aoi)
                .filterDate(args['start_date'], args['end_date'])
                .filter(ee.Filter.lt('CLOUDY_PIXEL_PERCENTAGE', 20)))
                
            s2_image = s2_collection.first()
            if s2_image:
                s2_url = s2_image.getDownloadURL({'scale': 10, 'region': aoi})

        # Return pure JSON to stdout
        return {
            "s1": s1_url,
            "s2": s2_url
        }

    except Exception as e:
        return {"error": str(e)}

if __name__ == "__main__":
    try:
        result = main()
        # Only print the JSON result to stdout
        print(json.dumps(result))
    except Exception as e:
        # Only print the JSON error to stdout
        print(json.dumps({"error": f"Fatal error: {str(e)}"}))
        sys.exit(1)