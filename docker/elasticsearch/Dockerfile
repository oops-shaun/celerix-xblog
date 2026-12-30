FROM docker.elastic.co/elasticsearch/elasticsearch:8.12.0
COPY ik.zip /tmp/ik.zip
RUN bin/elasticsearch-plugin install --batch file:///tmp/ik.zip
