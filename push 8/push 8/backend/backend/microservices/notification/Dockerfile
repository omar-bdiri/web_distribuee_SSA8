FROM python:3.12-slim
WORKDIR /w
COPY requirements*.txt ./
RUN pip install -q --root-user-action=ignore -r requirements-dev.txt
COPY . .
CMD ["python","-m","app.main"]
