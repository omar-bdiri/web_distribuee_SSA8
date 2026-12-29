FROM composer:2 AS vendor
WORKDIR /app
COPY . .
RUN composer install --no-dev --no-scripts --no-interaction --prefer-dist --optimize-autoloader

FROM php:8.3-apache
ENV APP_ENV=prod APP_DEBUG=0
WORKDIR /var/www/html
COPY --from=vendor /app ./
# Apache serves public/ and sends every other address to Symfony
RUN sed -i 's#/var/www/html#/var/www/html/public#' /etc/apache2/sites-available/000-default.conf \
 && printf 'ServerName localhost\n<Directory /var/www/html/public>\n  FallbackResource /index.php\n</Directory>\n' > /etc/apache2/conf-enabled/symfony.conf \
 && php bin/console cache:warmup \
 && chown -R www-data:www-data var
EXPOSE 80
