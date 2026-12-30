module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0
module load Java/21.0.2

# python -m venv .venv
source .venv/bin/activate
# pip install -r requirements.txt

./mvnw clean package
