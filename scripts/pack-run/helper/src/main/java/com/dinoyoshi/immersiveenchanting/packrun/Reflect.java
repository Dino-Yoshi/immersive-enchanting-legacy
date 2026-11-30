package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reads and writes private members by reflection, so the helper does not compile against the mods
 * it checks. Each member is looked up by any of its names, so a Minecraft SRG name also works.
 */
final class Reflect {

  private Reflect() {}

  static Class<?> type(String className) {
    try {
      return Class.forName(className);
    } catch (ClassNotFoundException e) {
      throw new IllegalStateException(e);
    }
  }

  static Field field(Class<?> type, String... names) {
    for (String name : names) {
      try {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
      } catch (NoSuchFieldException e) {
        // the next name may be the one this build uses
      }
    }
    throw new IllegalStateException("no field " + String.join(" or ", names) + " in " + type);
  }

  static Method method(Class<?> type, Class<?> parameter, String... names) {
    for (String name : names) {
      try {
        Method method = type.getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        return method;
      } catch (NoSuchMethodException e) {
        // the next name may be the one this build uses
      }
    }
    throw new IllegalStateException("no method " + String.join(" or ", names) + " in " + type);
  }

  /** Calls the public method of that name and argument count on an object of the given type. */
  static Object call(Class<?> type, Object target, String name, Object... arguments) {
    for (Method method : type.getMethods()) {
      if (method.getName().equals(name) && method.getParameterCount() == arguments.length) {
        try {
          return method.invoke(target, arguments);
        } catch (ReflectiveOperationException e) {
          throw new IllegalStateException(e);
        }
      }
    }
    throw new IllegalStateException("no method " + name + " in " + type);
  }

  static Object get(Field field, Object target) {
    try {
      return field.get(target);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  static void set(Field field, Object target, Object value) {
    try {
      field.set(target, value);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  static Object invoke(Method method, Object target, Object argument) {
    try {
      return method.invoke(target, argument);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  static Object constant(Class<?> type, String name) {
    for (Object value : type.getEnumConstants()) {
      if (((Enum<?>) value).name().equals(name)) {
        return value;
      }
    }
    throw new IllegalArgumentException("no " + name + " in " + type.getName());
  }
}
